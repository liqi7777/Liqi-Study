package com.jz.test.redistest.PathAlgorithm;

import java.util.*;

/**
 * @author liqi
 * create  2026/11/30 16:04
 */

/**
 * Dijkstra 单源最短路径示例：邻接表保存有向边，双向道路通过两条边表示。
 * 边权必须为有限非负数；每次取出累计距离最小的有效记录并松弛出边。
 * 优先队列不支持更新已有条目，因此改善距离时插入新记录，出队时丢弃旧记录。
 * 终点不可达时返回空路径和正无穷；起终点相同时路径仅含该节点、成本为零。
 */
public class Dijkstra {

    /**
     * 道路边
     */
    static class Edge {

        String to;
        double weight;

        public Edge(String to, double weight) {
            this.to = to;
            this.weight = weight;
        }
    }

    /**
     * 优先队列中的节点
     */
    static class Node {

        String id;
        double distance;

        public Node(String id, double distance) {
            this.id = id;
            this.distance = distance;
        }
    }

    /**
     * 路径规划结果
     */
    static class PathResult {

        List<String> path;
        double totalCost;

        public PathResult(List<String> path,
                          double totalCost) {
            this.path = path;
            this.totalCost = totalCost;
        }

        @Override
        public String toString() {
            return "path=" + path
                    + ", totalCost=" + totalCost;
        }
    }

    // 邻接表：节点 -> 出边集合
    private final Map<String, List<Edge>> graph =
            new HashMap<>();

    /**
     * 添加有向道路
     */
    public void addEdge(String from,
                        String to,
                        double weight) {

        if (!Double.isFinite(weight) || weight < 0) {
            throw new IllegalArgumentException(
                    "道路权重必须为有限非负数");
        }

        graph.computeIfAbsent(
                from, k -> new ArrayList<>()
        ).add(new Edge(to, weight));

        graph.computeIfAbsent(
                to, k -> new ArrayList<>()
        );
    }

    /**
     * 添加双向道路
     */
    public void addBidirectionalEdge(
            String from, String to, double weight) {

        addEdge(from, to, weight);
        addEdge(to, from, weight);
    }

    /**
     * 计算起点到终点的最短路径
     */
    public PathResult shortestPath(
            String start, String target) {

        if (!graph.containsKey(start)
                || !graph.containsKey(target)) {
            throw new IllegalArgumentException(
                    "起点或终点不存在");
        }

        // 起点到各个节点的最短距离
        Map<String, Double> dist = new HashMap<>();

        // 记录前驱节点
        Map<String, String> prev = new HashMap<>();

        // 按累计距离从小到大排序
        PriorityQueue<Node> queue =
                new PriorityQueue<>(
                        Comparator.comparingDouble(
                                n -> n.distance)
                );

        // 初始化
        dist.put(start, 0.0);
        queue.offer(new Node(start, 0.0));

        while (!queue.isEmpty()) {

            Node current = queue.poll();

            String u = current.id;

            // 跳过已经失效的队列记录
            if (current.distance >
                    dist.getOrDefault(
                            u, Double.POSITIVE_INFINITY)) {
                continue;
            }

            // 终点距离已经确定，提前结束
            if (u.equals(target)) {
                break;
            }

            List<Edge> edges = graph.get(u);

            for (Edge edge : edges) {

                String v = edge.to;

                double newDist =
                        current.distance + edge.weight;

                double oldDist = dist.getOrDefault(
                        v, Double.POSITIVE_INFINITY);

                // 松弛操作
                if (newDist < oldDist) {

                    dist.put(v, newDist);

                    prev.put(v, u);

                    queue.offer(
                            new Node(v, newDist)
                    );
                }
            }
        }

        // 目标节点不可达
        if (!dist.containsKey(target)) {
            return new PathResult(
                    Collections.emptyList(),
                    Double.POSITIVE_INFINITY
            );
        }

        // 从终点反向还原路径
        LinkedList<String> path = new LinkedList<>();

        String node = target;

        while (node != null) {

            path.addFirst(node);

            node = prev.get(node);
        }

        return new PathResult(
                path, dist.get(target)
        );
    }

    public static void main(String[] args) {

        Dijkstra graph = new Dijkstra();

        graph.addBidirectionalEdge("A", "B", 4);
        graph.addBidirectionalEdge("A", "C", 2);
        graph.addBidirectionalEdge("B", "C", 1);
        graph.addBidirectionalEdge("B", "D", 5);
        graph.addBidirectionalEdge("C", "D", 8);
        graph.addBidirectionalEdge("C", "E", 10);
        graph.addBidirectionalEdge("D", "E", 2);
        graph.addBidirectionalEdge("D", "F", 6);
        graph.addBidirectionalEdge("E", "F", 3);

        PathResult result =
                graph.shortestPath("A", "F");

        System.out.println(result);
    }
}
