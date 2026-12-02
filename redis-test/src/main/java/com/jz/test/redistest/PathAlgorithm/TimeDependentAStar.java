package com.jz.test.redistest.PathAlgorithm;

/**
 * @author liqi
 * create  2026/12/2 10:03
 */

import java.util.*;

/**
 * TD-A*（Time-dependent A*）
 * 时间依赖型 A* 路径规划算法
 * <p>
 * 适用于满足 FIFO 原则的时变道路网络。
 * <p>
 * 坐标单位：米
 * 速度单位：米/秒
 * 时间单位：秒
 */

/**
 * 时变 A* 的坐标版本：g 为已用时间，h 为直线距离除以速度上界。
 * 调用方须保证每条道路的到达时间函数满足 FIFO，即先进入不会比后进入更晚到达。
 * 搜索只检查实际遇到的道路耗时是否小于直线距离 / 最大速度，不能验证整个时间函数的 FIFO 性质。
 * 每个节点仅保留最早到达时间，目标不可达时返回空路径和正无穷到达时间。
 */
public class TimeDependentAStar {

    private static final double INF =
            Double.POSITIVE_INFINITY;

    /**
     * 车辆在道路网络中的最大速度上界
     */
    private final double maxSpeed;

    /**
     * 道路节点集合
     */
    private final Map<String, RoadNode> nodes =
            new HashMap<>();

    /**
     * 道路邻接表
     */
    private final Map<String, List<Edge>> graph =
            new HashMap<>();

    public TimeDependentAStar(double maxSpeed) {

        if (!Double.isFinite(maxSpeed) || maxSpeed <= 0) {
            throw new IllegalArgumentException(
                    "最大速度必须大于0");
        }

        this.maxSpeed = maxSpeed;
    }

    // ==================================================
    // 1. 道路节点
    // ==================================================

    static class RoadNode {

        final String id;

        final double x;

        final double y;

        public RoadNode(String id, double x, double y) {

            this.id = id;
            this.x = x;
            this.y = y;
        }
    }

    // ==================================================
    // 2. 时变道路权重函数
    // ==================================================

    @FunctionalInterface
    public interface TravelTimeFunction {

        /**
         * 根据预计进入道路的时间，
         * 计算该道路所需要的通行时间。
         *
         * @param enterTime 进入道路的时间（秒）
         * @return 道路通行时间（秒）
         */
        double calculate(double enterTime);
    }

    // ==================================================
    // 3. 道路边
    // ==================================================

    static class Edge {

        final String to;

        final TravelTimeFunction timeFunction;

        public Edge(String to,
                    TravelTimeFunction timeFunction) {

            this.to = to;
            this.timeFunction = timeFunction;
        }

        public double getTravelTime(double enterTime) {

            return timeFunction.calculate(enterTime);
        }
    }

    // ==================================================
    // 4. 优先队列中的搜索节点
    // ==================================================

    static class SearchNode {

        final String id;

        // 预计到达当前节点的时间
        final double arrivalTime;

        // 起点到当前节点的累计耗时
        final double g;

        // 当前节点到终点的估计耗时
        final double h;

        // 预计总耗时
        final double f;

        public SearchNode(String id,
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

    // ==================================================
    // 5. 路径规划结果
    // ==================================================

    static class PathResult {

        final List<String> path;

        final double departureTime;

        final double arrivalTime;

        final double totalTravelTime;

        final int expandedCount;

        public PathResult(List<String> path,
                          double departureTime,
                          double arrivalTime,
                          int expandedCount) {

            this.path = Collections.unmodifiableList(
                    new ArrayList<>(path));

            this.departureTime = departureTime;

            this.arrivalTime = arrivalTime;

            this.totalTravelTime =
                    arrivalTime - departureTime;

            this.expandedCount = expandedCount;
        }

        public boolean isReachable() {

            return Double.isFinite(arrivalTime);
        }

        @Override
        public String toString() {

            return "最短路径：" + path
                    + "\n出发时间：" + formatTime(departureTime)
                    + "\n到达时间：" + formatTime(arrivalTime)
                    + "\n累计耗时：" + totalTravelTime + " 秒"
                    + "\n搜索节点次数：" + expandedCount;
        }
    }

    // ==================================================
    // 6. 添加道路节点
    // ==================================================

    public void addNode(String id, double x, double y) {

        if (id == null || nodes.containsKey(id)) {
            throw new IllegalArgumentException(
                    "节点为空或重复：" + id);
        }

        if (!Double.isFinite(x) || !Double.isFinite(y)) {
            throw new IllegalArgumentException(
                    "节点坐标非法");
        }

        nodes.put(id, new RoadNode(id, x, y));

        graph.put(id, new ArrayList<>());
    }

    // ==================================================
    // 7. 添加时变有向道路
    // ==================================================

    public void addEdge(String from,
                        String to,
                        TravelTimeFunction timeFunction) {

        if (!nodes.containsKey(from)
                || !nodes.containsKey(to)) {

            throw new IllegalArgumentException(
                    "道路节点不存在");
        }

        Objects.requireNonNull(timeFunction);

        graph.get(from).add(
                new Edge(to, timeFunction));
    }

    /**
     * 添加固定通行时间的道路
     */
    public void addEdge(String from,
                        String to,
                        double travelTime) {

        if (!Double.isFinite(travelTime)
                || travelTime < 0) {

            throw new IllegalArgumentException(
                    "道路通行时间非法");
        }

        addEdge(from, to, enterTime -> travelTime);
    }

    // ==================================================
    // 8. A* 启发函数
    // ==================================================

    private double heuristic(String from, String target) {

        RoadNode a = nodes.get(from);

        RoadNode b = nodes.get(target);

        // 两点之间的直线距离
        double distance = Math.hypot(
                a.x - b.x,
                a.y - b.y
        );

        // 理论最短通行时间
        return distance / maxSpeed;
    }

    // ==================================================
    // 9. TD-A* 核心路径规划算法
    // ==================================================

    public PathResult shortestPath(String start,
                                   String target,
                                   double departureTime) {

        if (!nodes.containsKey(start)
                || !nodes.containsKey(target)) {

            throw new IllegalArgumentException(
                    "起点或终点不存在");
        }

        if (!Double.isFinite(departureTime)) {

            throw new IllegalArgumentException(
                    "出发时间非法");
        }

        // 记录起点到各个节点的最早到达时间
        Map<String, Double> arrivalTimes =
                new HashMap<>();

        // 记录最短路径的前驱节点
        Map<String, String> prev =
                new HashMap<>();

        // 优先按照 f 排序
        // f 相同时，优先选择 h 较小的节点
        PriorityQueue<SearchNode> openSet =
                new PriorityQueue<>(
                        Comparator
                                .comparingDouble(
                                        (SearchNode n) -> n.f)
                                .thenComparingDouble(n -> n.h)
                );

        // 初始化起点的到达时间
        arrivalTimes.put(start, departureTime);

        // 将起点加入优先队列
        openSet.offer(
                new SearchNode(
                        start,
                        departureTime,
                        departureTime,
                        heuristic(start, target)
                )
        );

        int expandedCount = 0;

        while (!openSet.isEmpty()) {

            // 取出 f 值最小的节点
            SearchNode current = openSet.poll();

            String u = current.id;

            // 跳过已经失效的旧搜索记录
            if (current.arrivalTime >
                    arrivalTimes.getOrDefault(u, INF)) {

                continue;
            }

            expandedCount++;

            // 目标节点被有效取出，搜索结束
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

                // ======================================
                // TD-A* 核心逻辑开始
                // ======================================

                // 1. 预计到达当前节点的时间
                //    也是本次道路时间函数的输入
                double enterTime = current.arrivalTime;

                // 2. 根据进入时间计算道路通行时间
                double travelTime =
                        edge.getTravelTime(enterTime);

                // 永久不可达或有效通行函数返回不可达
                if (travelTime == INF) {

                    continue;
                }

                if (!Double.isFinite(travelTime)
                        || travelTime < 0) {

                    throw new IllegalArgumentException(
                            "道路时间函数返回非法权重");
                }

                // 检查启发函数所依赖的最低通行时间约束
                if (travelTime < heuristic(u, v)) {

                    throw new IllegalArgumentException(
                            "道路通行时间小于理论最短时间");
                }

                // 3. 计算预计到达下一节点的时间
                double newArrivalTime =
                        enterTime + travelTime;

                // 4. 获取之前记录的最早到达时间
                double oldArrivalTime =
                        arrivalTimes.getOrDefault(v, INF);

                // 5. 松弛操作
                if (newArrivalTime < oldArrivalTime) {

                    // 更新最早到达时间
                    arrivalTimes.put(v, newArrivalTime);

                    // 更新前驱节点
                    prev.put(v, u);

                    // 计算到目标节点的启发函数
                    double h = heuristic(v, target);

                    // 将新的搜索记录加入优先队列
                    openSet.offer(
                            new SearchNode(
                                    v,
                                    newArrivalTime,
                                    departureTime,
                                    h
                            )
                    );
                }

                // ======================================
                // TD-A* 核心逻辑结束
                // ======================================
            }
        }

        // 目标节点不可达
        return new PathResult(
                Collections.emptyList(),
                departureTime,
                INF,
                expandedCount
        );
    }

    // ==================================================
    // 10. 还原完整最短路径
    // ==================================================

    private List<String> buildPath(
            Map<String, String> prev,
            String target) {

        LinkedList<String> path = new LinkedList<>();

        String current = target;

        while (current != null) {

            path.addFirst(current);

            current = prev.get(current);
        }

        return path;
    }

    // ==================================================
    // 11. 时间格式化工具
    // ==================================================

    public static String formatTime(double seconds) {

        if (!Double.isFinite(seconds)) {
            return "不可达";
        }

        long totalSeconds = Math.round(seconds);

        long day = Math.floorDiv(totalSeconds, 86400L);

        long secondOfDay =
                Math.floorMod(totalSeconds, 86400L);

        long hour = secondOfDay / 3600;

        long minute = secondOfDay % 3600 / 60;

        long second = secondOfDay % 60;

        String time = String.format(
                "%02d:%02d:%02d",
                hour, minute, second
        );

        return day == 0 ? time : "D" + day + " " + time;
    }

    // ==================================================
    // 12. 测试方法
    // ==================================================

    public static void main(String[] args) {

        // 假设车辆最大速度为 5m/s
        TimeDependentAStar aStar =
                new TimeDependentAStar(5.0);

        // 添加道路节点及坐标
        aStar.addNode("A", 0, 0);
        aStar.addNode("B", 300, 0);
        aStar.addNode("C", 300, -200);
        aStar.addNode("D", 500, 0);

        // 添加固定通行时间道路
        aStar.addEdge("A", "B", 60.0);
        aStar.addEdge("A", "C", 80.0);
        aStar.addEdge("C", "D", 80.0);

        // 添加时变道路 B -> D
        aStar.addEdge("B", "D", enterTime -> {

            // 10:01:00 开始拥堵
            double congestionStart = 10 * 3600 + 60;

            if (enterTime >= congestionStart) {

                // 拥堵后的通行时间
                return 180.0;
            }

            // 正常情况下的通行时间
            return 40.0;
        });

        // ----------------------------------------------
        // 测试一：10:00:00 出发
        // ----------------------------------------------

        double departureTime1 = 10 * 3600;

        PathResult result1 = aStar.shortestPath(
                "A",
                "D",
                departureTime1
        );

        System.out.println("===== 测试一 =====");

        System.out.println(result1);

        // ----------------------------------------------
        // 测试二：09:59:30 出发
        // ----------------------------------------------

        double departureTime2 = 10 * 3600 - 30;

        PathResult result2 = aStar.shortestPath(
                "A",
                "D",
                departureTime2
        );

        System.out.println("\n===== 测试二 =====");

        System.out.println(result2);
    }
}
