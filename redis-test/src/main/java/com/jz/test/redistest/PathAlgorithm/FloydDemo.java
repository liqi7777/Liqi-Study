package com.jz.test.redistest.PathAlgorithm;


import java.util.Arrays;

/**
 * @author liqi
 * create  2026/12/1 10:41
 */

/**
 * Floyd 全源最短距离的最小演示：矩阵下标 0～3 对应 A～D。
 * 外层 k 依次允许各节点作为中转点，dist[i][j] 比较原距离与经 k 的距离。
 * 正无穷表示没有已知路径；该示例只计算距离，不保存路径的下一跳。
 */
public class FloydDemo {

    private static final double INF =
            Double.POSITIVE_INFINITY;

    public static void main(String[] args) {

        // 1. 初始化道路邻接矩阵
        double[][] dist = {
                {0, 3, 10, INF},
                {3, 0, 2, 8},
                {10, 2, 0, 1},
                {INF, 8, 1, 0}
        };

        int n = dist.length;

        // 2. Floyd 核心算法
        for (int k = 0; k < n; k++) {

            for (int i = 0; i < n; i++) {

                for (int j = 0; j < n; j++) {

                    double newDist =
                            dist[i][k] + dist[k][j];

                    if (newDist < dist[i][j]) {

                        dist[i][j] = newDist;
                    }
                }
            }
        }

        // 3. 打印最短距离矩阵
        for (double[] row : dist) {
            System.out.println(Arrays.toString(row));
        }

        // 4. 查询任意两个节点的最短距离
        System.out.println("A -> D: " + dist[0][3]);
        System.out.println("B -> D: " + dist[1][3]);
    }
}
