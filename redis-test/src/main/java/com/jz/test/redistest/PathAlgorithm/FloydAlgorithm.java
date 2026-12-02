package com.jz.test.redistest.PathAlgorithm;

import java.util.*;

/**
 * @author liqi
 * create  2026/12/1 10:57
 */
/**
 * Floyd 全源最短路径：适合节点数较少、需要反复查询任意两点的场景。
 * graph 保存原始有向边，dist 保存计算结果，next[i][j] 保存从 i 去 j 的第一跳。
 * 三重循环依次引入中转点，时间复杂度 O(V³)，矩阵空间复杂度 O(V²)。
 * 添加、修改或删除道路后必须重新调用 calculate；不可达距离为正无穷、路径为空。
 * 重复添加同一有向边保留较小权重；updateEdge 则直接替换该方向的权重。
 */
public class FloydAlgorithm {

    private static final double INF =
            Double.POSITIVE_INFINITY;

    // 节点编号与数组下标的映射
    private final Map<String, Integer> nodeIndex =
            new HashMap<>();

    // 数组下标与节点编号的映射
    private final List<String> nodes;

    // 原始道路权重矩阵
    private final double[][] graph;

    // 最短距离矩阵
    private double[][] dist;

    // 下一跳矩阵
    private int[][] next;

    private boolean calculated = false;

    public FloydAlgorithm(List<String> nodeIds) {

        this.nodes = new ArrayList<>(nodeIds);

        int n = nodes.size();

        graph = new double[n][n];

        for (int i = 0; i < n; i++) {

            if (nodeIndex.put(nodes.get(i), i) != null) {
                throw new IllegalArgumentException(
                        "存在重复节点：" + nodes.get(i));
            }

            Arrays.fill(graph[i], INF);

            graph[i][i] = 0;
        }
    }

    /**
     * 获取节点下标
     */
    private int indexOf(String nodeId) {

        Integer index = nodeIndex.get(nodeId);

        if (index == null) {
            throw new IllegalArgumentException(
                    "节点不存在：" + nodeId);
        }

        return index;
    }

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

        int i = indexOf(from);
        int j = indexOf(to);

        graph[i][j] = Math.min(graph[i][j], weight);

        calculated = false;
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
     * 修改有向道路权重
     */
    public void updateEdge(String from,
                           String to,
                           double weight) {

        if (!Double.isFinite(weight) || weight < 0) {
            throw new IllegalArgumentException(
                    "道路权重必须为有限非负数");
        }

        int i = indexOf(from);
        int j = indexOf(to);

        graph[i][j] = i == j ? 0 : weight;

        calculated = false;
    }

    /**
     * 封闭有向道路
     */
    public void removeEdge(String from, String to) {

        int i = indexOf(from);
        int j = indexOf(to);

        graph[i][j] = i == j ? 0 : INF;

        calculated = false;
    }

    /**
     * 执行 Floyd 全源最短路径计算
     */
    public void calculate() {

        int n = nodes.size();

        dist = new double[n][n];
        next = new int[n][n];

        // 初始化距离及下一跳矩阵
        for (int i = 0; i < n; i++) {

            dist[i] = graph[i].clone();

            Arrays.fill(next[i], -1);

            for (int j = 0; j < n; j++) {

                if (dist[i][j] != INF) {
                    next[i][j] = j;
                }
            }
        }

        // Floyd 核心算法
        for (int k = 0; k < n; k++) {

            for (int i = 0; i < n; i++) {

                // 无法到达中间节点
                if (dist[i][k] == INF) {
                    continue;
                }

                for (int j = 0; j < n; j++) {

                    if (dist[k][j] == INF) {
                        continue;
                    }

                    double newDist =
                            dist[i][k] + dist[k][j];

                    if (newDist < dist[i][j]) {

                        dist[i][j] = newDist;

                        // 经 k 更短时，从 i 出发的第一跳与前往 k 的第一跳相同。
                        next[i][j] = next[i][k];
                    }
                }
            }
        }

        calculated = true;
    }

    private void checkCalculated() {

        if (!calculated) {
            throw new IllegalStateException(
                    "道路矩阵未计算或已发生变化");
        }
    }

    /**
     * 查询最短距离
     */
    public double getDistance(String from, String to) {

        checkCalculated();

        return dist[indexOf(from)][indexOf(to)];
    }

    /**
     * 判断目标节点是否可达
     */
    public boolean isReachable(String from, String to) {

        return Double.isFinite(getDistance(from, to));
    }

    /**
     * 获取完整最短路径
     */
    public List<String> getPath(String from, String to) {

        checkCalculated();

        int i = indexOf(from);
        int j = indexOf(to);

        if (next[i][j] == -1) {
            return Collections.emptyList();
        }

        List<String> path = new ArrayList<>();

        path.add(nodes.get(i));

        while (i != j) {

            i = next[i][j];

            path.add(nodes.get(i));
        }

        return path;
    }

    public static void main(String[] args) {

        FloydAlgorithm floyd = new FloydAlgorithm(
                Arrays.asList("A", "B", "C", "D")
        );

        floyd.addBidirectionalEdge("A", "B", 3);
        floyd.addBidirectionalEdge("A", "C", 10);
        floyd.addBidirectionalEdge("B", "C", 2);
        floyd.addBidirectionalEdge("B", "D", 8);
        floyd.addBidirectionalEdge("C", "D", 1);

        // 一次性计算全部节点
        floyd.calculate();

        // 后续直接查询
        System.out.println(
                "最短距离：" + floyd.getDistance("A", "D"));

        System.out.println(
                "最短路径：" + floyd.getPath("A", "D"));

        // 模拟 B -> C 道路封闭
        floyd.removeEdge("B", "C");

        // 道路发生变化，重新计算
        floyd.calculate();

        System.out.println(
                "封路后距离：" + floyd.getDistance("A", "D"));

        System.out.println(
                "封路后路径：" + floyd.getPath("A", "D"));
    }
}
