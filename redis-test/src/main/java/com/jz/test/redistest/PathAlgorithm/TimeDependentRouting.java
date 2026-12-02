package com.jz.test.redistest.PathAlgorithm;

/**
 * @author liqi
 * create  2026/12/1 16:55
 */

import java.util.*;

/**
 * 通用时变路由示例：道路耗时由进入道路的时刻决定。
 * 到达下一节点的时刻 = 当前到达时刻 + 该时刻的道路耗时；时间单位由调用方统一。
 * 正确性要求 FIFO：若 t1 <= t2，则 t1 + cost(t1) <= t2 + cost(t2)。
 * 算法只保留每个节点的最早到达时刻，不主动等待；调用方须保证时间函数满足 FIFO。
 * 自定义启发函数须为非负的剩余耗时下界；传入零启发值即退化为时变 Dijkstra。
 * 返回正无穷表示该次进入无法通行；不可达结果为空路径和正无穷到达时间。
 */
public class TimeDependentRouting {

    private static final double INF =
            Double.POSITIVE_INFINITY;

    /**
     * 道路时间函数
     */
    @FunctionalInterface
    public interface TravelTimeFunction {

        double calculate(double enterTime);
    }

    /**
     * 启发函数：返回剩余通行时间下界
     */
    @FunctionalInterface
    public interface HeuristicFunction {

        double estimate(String from, String target);
    }

    /**
     * 道路边
     */
    static class Edge {

        final String to;

        final TravelTimeFunction travelTimeFunction;

        public Edge(
                String to,
                TravelTimeFunction travelTimeFunction) {

            this.to = to;
            this.travelTimeFunction = travelTimeFunction;
        }

        public double getTravelTime(double enterTime) {

            return travelTimeFunction.calculate(enterTime);
        }
    }

    /**
     * 搜索节点
     */
    static class SearchNode {

        final String id;

        // 预计到达当前节点的时间
        final double arrivalTime;

        // 从起点到当前节点的累计耗时
        final double g;

        // 预计到达目标节点的剩余耗时下界
        final double h;

        // 预计总耗时下界
        final double f;

        public SearchNode(
                String id,
                double arrivalTime,
                double departureTime,
                double h) {

            this.id = id;
            this.arrivalTime = arrivalTime;

            this.g = arrivalTime - departureTime;
            this.h = h;
            this.f = g + h;
        }
    }

    /**
     * 路径规划结果
     */
    static class PathResult {

        final List<String> path;

        final double departureTime;

        final double arrivalTime;

        final double totalTravelTime;

        final int expandedCount;

        public PathResult(
                List<String> path,
                double departureTime,
                double arrivalTime,
                int expandedCount) {

            this.path = path;
            this.departureTime = departureTime;
            this.arrivalTime = arrivalTime;

            this.totalTravelTime =
                    arrivalTime - departureTime;

            this.expandedCount = expandedCount;
        }

        @Override
        public String toString() {

            return "path=" + path
                    + ", departureTime=" + departureTime
                    + ", arrivalTime=" + arrivalTime
                    + ", totalTravelTime=" + totalTravelTime
                    + ", expandedCount=" + expandedCount;
        }
    }

    // 道路邻接表
    private final Map<String, List<Edge>> graph =
            new HashMap<>();

    /**
     * 添加有向道路
     */
    public void addEdge(
            String from,
            String to,
            TravelTimeFunction function) {

        Objects.requireNonNull(from);
        Objects.requireNonNull(to);
        Objects.requireNonNull(function);

        graph.computeIfAbsent(
                from, k -> new ArrayList<>()
        ).add(new Edge(to, function));

        graph.computeIfAbsent(
                to, k -> new ArrayList<>()
        );
    }

    /**
     * 添加固定通行时间的道路
     */
    public void addEdge(
            String from,
            String to,
            double travelTime) {

        if (!Double.isFinite(travelTime)
                || travelTime < 0) {

            throw new IllegalArgumentException(
                    "通行时间非法");
        }

        addEdge(from, to, t -> travelTime);
    }

    /**
     * TD-Dijkstra
     * <p>
     * 启发函数始终为 0
     */
    public PathResult dijkstra(
            String start,
            String target,
            double departureTime) {

        return shortestPath(
                start,
                target,
                departureTime,
                (from, to) -> 0.0
        );
    }

    /**
     * TD-A* 通用搜索
     * <p>
     * 要求道路时间函数满足 FIFO，
     * 启发函数为合法的剩余时间下界。
     */
    public PathResult shortestPath(
            String start,
            String target,
            double departureTime,
            HeuristicFunction heuristic) {

        if (!graph.containsKey(start)
                || !graph.containsKey(target)) {

            throw new IllegalArgumentException(
                    "起点或终点不存在");
        }

        if (!Double.isFinite(departureTime)) {

            throw new IllegalArgumentException(
                    "出发时间非法");
        }

        Objects.requireNonNull(heuristic);

        // 记录到达各节点的最早时间
        Map<String, Double> arrivalTimes =
                new HashMap<>();

        // 记录前驱节点
        Map<String, String> prev =
                new HashMap<>();

        // 按 f 排序，h=0 时就是 Dijkstra
        PriorityQueue<SearchNode> queue =
                new PriorityQueue<>(
                        Comparator.comparingDouble(
                                (SearchNode n) -> n.f
                        ).thenComparingDouble(n -> n.h)
                );

        arrivalTimes.put(start, departureTime);

        queue.offer(
                new SearchNode(
                        start,
                        departureTime,
                        departureTime,
                        getHeuristic(
                                heuristic, start, target)
                )
        );

        int expandedCount = 0;

        while (!queue.isEmpty()) {

            SearchNode current = queue.poll();

            String u = current.id;

            // 跳过旧记录
            if (current.arrivalTime >
                    arrivalTimes.getOrDefault(u, INF)) {

                continue;
            }

            expandedCount++;

            // 目标节点被有效取出
            if (u.equals(target)) {

                return new PathResult(
                        buildPath(prev, target),
                        departureTime,
                        current.arrivalTime,
                        expandedCount
                );
            }

            // 遍历当前节点的所有相邻道路
            for (Edge edge : graph.get(u)) {

                String v = edge.to;

                // 1. 预计进入道路的时间
                double enterTime =
                        current.arrivalTime;

                // 2. 计算该时刻的道路通行成本
                double travelTime =
                        edge.getTravelTime(enterTime);

                // INF 表示无法通过该道路
                if (travelTime == INF) {
                    continue;
                }

                if (!Double.isFinite(travelTime)
                        || travelTime < 0) {

                    throw new IllegalArgumentException(
                            "道路时间函数返回非法成本");
                }

                // 3. 预计到达下一节点的时间
                double newArrivalTime =
                        enterTime + travelTime;

                double oldArrivalTime =
                        arrivalTimes.getOrDefault(v, INF);

                // 4. 松弛操作
                if (newArrivalTime < oldArrivalTime) {

                    arrivalTimes.put(v, newArrivalTime);

                    prev.put(v, u);

                    double h =
                            getHeuristic(
                                    heuristic, v, target);

                    queue.offer(
                            new SearchNode(
                                    v,
                                    newArrivalTime,
                                    departureTime,
                                    h
                            )
                    );
                }
            }
        }

        // 目标不可达
        return new PathResult(
                Collections.emptyList(),
                departureTime,
                INF,
                expandedCount
        );
    }

    private double getHeuristic(
            HeuristicFunction heuristic,
            String from,
            String target) {

        if (from.equals(target)) {
            return 0.0;
        }

        double h = heuristic.estimate(from, target);

        if (!Double.isFinite(h) || h < 0) {

            throw new IllegalArgumentException(
                    "启发函数返回非法值");
        }

        return h;
    }

    /**
     * 还原完整路径
     */
    private List<String> buildPath(
            Map<String, String> prev,
            String target) {

        LinkedList<String> path =
                new LinkedList<>();

        String current = target;

        while (current != null) {

            path.addFirst(current);

            current = prev.get(current);
        }

        return path;
    }

    public static void main(String[] args) {

        TimeDependentRouting routing =
                new TimeDependentRouting();

        // 固定道路
        routing.addEdge("A", "B", 60.0);
        routing.addEdge("A", "C", 80.0);
        routing.addEdge("C", "D", 80.0);

        // 时变道路：第 60 秒开始拥堵
        routing.addEdge("B", "D", enterTime -> {

            if (enterTime >= 60) {
                return 180.0;
            }

            return 40.0;
        });

        // 从第 0 秒出发
        PathResult result1 =
                routing.dijkstra("A", "D", 0);

        System.out.println(result1);

        // 提前 30 秒出发
        PathResult result2 =
                routing.dijkstra("A", "D", -30);

        System.out.println(result2);
    }
}
