package com.jz.test.redistest.PathAlgorithm;


import java.util.Arrays;

/**
 * @author liqi
 * create  2026/12/1 10:41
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
