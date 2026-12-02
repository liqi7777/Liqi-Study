package com.jz.test.redistest.PathAlgorithm;

import java.util.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedList;

/**
 * @author liqi
 * create  2026/12/1 13:33
 */

/**
 * 基于欧几里得距离的静态 A* 最短路径示例。
 * g 是从起点累计的实际权重，h 是到终点的直线距离，f = g + h 决定搜索顺序。
 * 每条道路权重不得小于端点直线距离，保证 h 不高估剩余成本；坐标与权重须使用相同距离单位。
 * 队列允许同一节点存在多条记录，出队时根据 gScore 丢弃过期记录。
 * 无路径时返回空列表和正无穷；expandedCount 包含有效取出的终点。
 */
public class AStarAlgorithm {

    /**
     * 道路节点：保存节点坐标
     */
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

    /**
     * 道路边
     */
    static class Edge {

        final String to;

        final double weight;

        public Edge(String to, double weight) {
            this.to = to;
            this.weight = weight;
        }
    }

    /**
     * 搜索节点：存放在优先队列中
     */
    static class SearchNode {

        final String id;

        // 起点到当前节点的已知成本
        final double g;

        // 当前节点到终点的估计成本
        final double h;

        // 预计总成本
        final double f;

        public SearchNode(String id,
                          double g,
                          double h) {

            this.id = id;
            this.g = g;
            this.h = h;
            this.f = g + h;
        }
    }

    /**
     * 路径规划结果
     */
    static class PathResult {

        final List<String> path;

        final double totalCost;

        final int expandedCount;

        public PathResult(List<String> path,
                          double totalCost,
                          int expandedCount) {

            this.path = path;
            this.totalCost = totalCost;
            this.expandedCount = expandedCount;
        }

        @Override
        public String toString() {

            return "path=" + path
                    + ", totalCost=" + totalCost
                    + ", expandedCount=" + expandedCount;
        }
    }

    // 节点编号 -> 道路节点
    private final Map<String, RoadNode> nodes =
            new HashMap<>();

    // 节点编号 -> 相邻道路
    private final Map<String, List<Edge>> graph =
            new HashMap<>();

    /**
     * 添加道路节点
     */
    public void addNode(String id,
                        double x,
                        double y) {

        if (id == null || nodes.containsKey(id)) {
            throw new IllegalArgumentException(
                    "节点为空或重复：" + id);
        }

        if (!Double.isFinite(x) || !Double.isFinite(y)) {
            throw new IllegalArgumentException(
                    "节点坐标无效");
        }

        nodes.put(id, new RoadNode(id, x, y));

        graph.put(id, new ArrayList<>());
    }

    /**
     * 添加有向道路
     */
    public void addEdge(String from,
                        String to,
                        double weight) {

        if (!nodes.containsKey(from)
                || !nodes.containsKey(to)) {
            throw new IllegalArgumentException(
                    "道路节点不存在");
        }

        if (!Double.isFinite(weight) || weight < 0) {
            throw new IllegalArgumentException(
                    "道路权重必须是有限非负数");
        }

        // 本示例使用距离作为权重，
        // 因此道路距离不能小于两点直线距离
        if (weight < heuristic(from, to)) {
            throw new IllegalArgumentException(
                    "道路距离小于直线距离");
        }

        graph.get(from).add(
                new Edge(to, weight)
        );
    }

    /**
     * 添加双向道路
     */
    public void addBidirectionalEdge(
            String from,
            String to,
            double weight) {

        addEdge(from, to, weight);
        addEdge(to, from, weight);
    }

    /**
     * 启发函数：欧几里得距离
     */
    private double heuristic(String from,
                             String target) {

        RoadNode a = nodes.get(from);

        RoadNode b = nodes.get(target);

        return Math.hypot(
                a.x - b.x,
                a.y - b.y
        );
    }

    /**
     * A* 最短路径搜索
     */
    public PathResult shortestPath(
            String start, String target) {

        if (!nodes.containsKey(start)
                || !nodes.containsKey(target)) {
            throw new IllegalArgumentException(
                    "起点或终点不存在");
        }

        // 起点到各节点的已知最短成本
        Map<String, Double> gScore =
                new HashMap<>();

        // 前驱节点
        Map<String, String> prev =
                new HashMap<>();

        // 优先按照 f 排序
        // f 相同时优先选择 h 较小的节点
        PriorityQueue<SearchNode> openSet =
                new PriorityQueue<>(
                        Comparator
                                .comparingDouble(
                                        (SearchNode n) -> n.f)
                                .thenComparingDouble(n -> n.h)
                );

        // 初始化起始节点
        gScore.put(start, 0.0);

        openSet.offer(
                new SearchNode(
                        start,
                        0.0,
                        heuristic(start, target)
                )
        );

        int expandedCount = 0;

        while (!openSet.isEmpty()) {

            // 取出 f 最小的节点
            SearchNode current = openSet.poll();

            String u = current.id;

            // 跳过失效的旧记录
            if (current.g >
                    gScore.getOrDefault(
                            u, Double.POSITIVE_INFINITY)) {

                continue;
            }

            expandedCount++;

            // 目标节点被有效取出
            if (u.equals(target)) {

                return new PathResult(
                        buildPath(prev, target),
                        current.g,
                        expandedCount
                );
            }

            // 遍历当前节点的所有相邻道路
            for (Edge edge : graph.get(u)) {

                String v = edge.to;

                // 经过当前节点到达 v 的成本
                double newG =
                        current.g + edge.weight;

                double oldG =
                        gScore.getOrDefault(
                                v, Double.POSITIVE_INFINITY);

                // 松弛操作
                if (newG < oldG) {

                    // 更新实际路径成本
                    gScore.put(v, newG);

                    // 记录前驱节点
                    prev.put(v, u);

                    // 计算启发函数
                    double h = heuristic(v, target);

                    // 加入优先队列
                    openSet.offer(
                            new SearchNode(v, newG, h)
                    );
                }
            }
        }

        // 目标节点不可达
        return new PathResult(
                Collections.emptyList(),
                Double.POSITIVE_INFINITY,
                expandedCount
        );
    }

    /**
     * 反向还原完整路径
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

        AStarAlgorithm aStar =
                new AStarAlgorithm();

        // 添加道路节点及坐标
        aStar.addNode("A", 0, 0);
        aStar.addNode("B", 0, 3);
        aStar.addNode("C", 4, 0);
        aStar.addNode("D", 8, 0);
        aStar.addNode("G", 10, 0);

        // 添加道路
        aStar.addBidirectionalEdge("A", "B", 3);
        aStar.addBidirectionalEdge("A", "C", 4);
        aStar.addBidirectionalEdge("B", "G", 15);
        aStar.addBidirectionalEdge("C", "D", 4);
        aStar.addBidirectionalEdge("C", "G", 9);
        aStar.addBidirectionalEdge("D", "G", 2);

        // 执行 A* 最短路径搜索
        PathResult result =
                aStar.shortestPath("A", "G");

        System.out.println(result);
    }
}
