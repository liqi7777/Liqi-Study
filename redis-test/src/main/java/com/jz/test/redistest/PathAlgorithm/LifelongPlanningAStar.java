package com.jz.test.redistest.PathAlgorithm;

import java.util.*;
/**
 * @author liqi
 * create  2026/12/8 13:05
 */


/**
 * LPA* (Lifelong Planning A*)
 * <p>
 * 智慧港口增量路径规划算法
 * <p>
 * 支持：
 * 1. 有向带权图
 * 2. 道路拥堵、封闭、恢复
 * 3. 道路权重动态更新
 * 4. 增量最短路径修复
 * <p>
 * 使用顺序：添加节点和有向边 → initialize → computeShortestPath → getShortestPath。
 * 道路权重改变后，可批量调用更新方法，再调用 computeShortestPath 增量修复。
 * 初始化后拓扑固定；边权必须大于零，正无穷表示封路。
 * 各节点 h 必须非负、有限，目标节点 h 为零，且每条边满足启发式一致性。
 * 兼容 JDK 8 / JDK 17
 */
public class LifelongPlanningAStar {

    private static final double INF =
            Double.POSITIVE_INFINITY;

    // 所有节点
    private final Map<String, Node> nodes =
            new LinkedHashMap<>();

    // OPEN：按照 Key 排序的不一致节点
    private final NavigableSet<QueueEntry> open =
            new TreeSet<>();

    // 保存节点对应的队列记录，方便删除和更新
    private final Map<Node, QueueEntry> openIndex =
            new HashMap<>();

    private Node start;
    private Node goal;

    // 本轮搜索处理节点次数
    private int expandedCount;

    // 累计处理节点次数
    private long totalExpandedCount;

    // 是否打印搜索过程
    private boolean debug = true;

    private boolean initialized = false;

    // ========================================
    // 1. 节点定义
    // ========================================

    private static class Node {

        final String id;

        // g：当前已确认的从起点到该节点的代价；尚未发现路径时为正无穷。
        double g = INF;

        // rhs：基于所有前驱当前 g 值计算的一步前瞻代价；起点固定为 0。
        double rhs = INF;

        // 到目标节点的启发式估计
        final double h;

        // 入边：用于查询前驱节点
        final List<Edge> incoming =
                new ArrayList<>();

        // 出边：用于查询后继节点
        final List<Edge> outgoing =
                new ArrayList<>();

        Node(String id, double h) {
            this.id = id;
            this.h = h;
        }

        // g 与 rhs 相等表示当前节点局部一致，无须放入 OPEN。
        boolean isConsistent() {
            return Double.compare(g, rhs) == 0;
        }
    }

    // ========================================
    // 2. 道路定义
    // ========================================

    private static class Edge {

        final Node from;
        final Node to;

        // 当前道路通行成本
        double cost;

        Edge(Node from, Node to, double cost) {
            this.from = from;
            this.to = to;
            this.cost = cost;
        }
    }

    // ========================================
    // 3. 双关键字 Key
    // ========================================

    private static class Key
            implements Comparable<Key> {

        final double k1;
        final double k2;

        Key(double k1, double k2) {
            this.k1 = k1;
            this.k2 = k2;
        }

        @Override
        public int compareTo(Key other) {

            // 字典序比较：先比较预计总代价 k1，再以 k2 打破平局。
            int result = Double.compare(
                    this.k1, other.k1
            );

            if (result != 0) {
                return result;
            }

            return Double.compare(
                    this.k2, other.k2
            );
        }

        @Override
        public String toString() {
            return "[" + k1 + ", " + k2 + "]";
        }
    }

    // ========================================
    // 4. 优先队列记录
    // ========================================

    private static class QueueEntry
            implements Comparable<QueueEntry> {

        final Node node;

        // 保存入队时的 Key 快照
        final Key key;

        QueueEntry(Node node, Key key) {
            this.node = node;
            this.key = key;
        }

        @Override
        public int compareTo(QueueEntry other) {

            int result = key.compareTo(other.key);

            if (result != 0) {
                return result;
            }

            // TreeSet 使用比较结果判断元素是否相同，Key 相同时还须用唯一 ID 区分节点。
            return node.id.compareTo(other.node.id);
        }
    }

    // ========================================
    // 5. 构建路网
    // ========================================

    public void addNode(String id, double h) {

        checkNotInitialized();

        if (id == null || id.isEmpty()) {
            throw new IllegalArgumentException(
                    "节点 ID 不能为空"
            );
        }

        if (!Double.isFinite(h) || h < 0) {
            throw new IllegalArgumentException(
                    "启发式函数必须为有限非负数"
            );
        }

        if (nodes.containsKey(id)) {
            throw new IllegalArgumentException(
                    "节点已存在：" + id
            );
        }

        nodes.put(id, new Node(id, h));
    }

    public void addEdge(
            String fromId,
            String toId,
            double cost) {

        checkNotInitialized();
        validateCost(cost);

        Node from = getNode(fromId);
        Node to = getNode(toId);

        // 本示例不允许相同方向的重复道路
        for (Edge edge : from.outgoing) {
            if (edge.to == to) {
                throw new IllegalArgumentException(
                        "道路已存在：" +
                                fromId + " -> " + toId
                );
            }
        }

        Edge edge = new Edge(from, to, cost);

        from.outgoing.add(edge);
        to.incoming.add(edge);
    }

    private Node getNode(String id) {

        Node node = nodes.get(id);

        if (node == null) {
            throw new IllegalArgumentException(
                    "节点不存在：" + id
            );
        }

        return node;
    }

    private void validateCost(double cost) {

        // 允许正数以及正无穷大
        // 不允许负数、0 和 NaN
        if (Double.isNaN(cost) || cost <= 0) {
            throw new IllegalArgumentException(
                    "道路权重必须大于 0"
            );
        }
    }

    // ========================================
    // 6. 初始化
    // ========================================

    /**
     * 重置搜索状态并指定起终点；可再次调用以重新开始，之前的搜索结果和统计会被清除。
     */
    public void initialize(
            String startId,
            String goalId) {

        Node newStart = getNode(startId);
        Node newGoal = getNode(goalId);

        if (newGoal.h != 0) {
            throw new IllegalArgumentException(
                    "目标节点的 h 必须为 0"
            );
        }

        // 检查当前所有道路的启发式一致性
        for (Node node : nodes.values()) {
            for (Edge edge : node.outgoing) {
                validateHeuristic(edge, edge.cost);
            }
        }

        this.start = newStart;
        this.goal = newGoal;

        open.clear();
        openIndex.clear();

        for (Node node : nodes.values()) {
            node.g = INF;
            node.rhs = INF;
        }

        // 起点的一步前瞻代价固定为 0
        start.rhs = 0;

        insertIntoQueue(start);

        expandedCount = 0;
        totalExpandedCount = 0;

        initialized = true;
    }

    // ========================================
    // 7. CalculateKey：计算节点优先级
    // ========================================

    private Key calculateKey(Node node) {

        double min = Math.min(
                node.g,
                node.rhs
        );

        // 双关键字为 [min(g,rhs)+h, min(g,rhs)]，优先处理可能影响目标的节点。
        double k1 = min + node.h;
        double k2 = min;

        return new Key(k1, k2);
    }

    // ========================================
    // 8. OPEN 队列管理
    // ========================================

    private void insertIntoQueue(Node node) {

        // 先移除旧快照，避免节点状态变化后 TreeSet 的排序依据发生变化。
        removeFromQueue(node);

        QueueEntry entry = new QueueEntry(
                node,
                calculateKey(node)
        );

        open.add(entry);
        openIndex.put(node, entry);
    }

    private void removeFromQueue(Node node) {

        QueueEntry entry = openIndex.remove(node);

        if (entry != null) {
            open.remove(entry);
        }
    }

    private Node pollNode() {

        QueueEntry entry = open.pollFirst();

        if (entry == null) {
            throw new IllegalStateException(
                    "OPEN 队列为空"
            );
        }

        openIndex.remove(entry.node);

        return entry.node;
    }

    private Key topKey() {

        if (open.isEmpty()) {
            return new Key(INF, INF);
        }

        return open.first().key;
    }

    // ========================================
    // 9. UpdateVertex：更新节点
    // ========================================

    private void updateVertex(Node node) {

        // 起点的 rhs 始终保持为 0
        if (node != start) {

            double minRhs = INF;

            // rhs(v) = min(g(u) + cost(u,v))；封闭边的代价为无穷，不会提供有限候选值。
            // 遍历所有前驱节点
            for (Edge edge : node.incoming) {

                double candidate =
                        edge.from.g + edge.cost;

                minRhs = Math.min(
                        minRhs,
                        candidate
                );
            }

            node.rhs = minRhs;
        }

        // 删除旧的队列记录
        removeFromQueue(node);

        // 只有不一致节点才进入 OPEN
        if (!node.isConsistent()) {
            insertIntoQueue(node);
        }
    }

    // ========================================
    // 10. ComputeShortestPath：核心搜索逻辑
    // ========================================

    /**
     * 处理受变化影响的不一致节点，直到目标一致且 OPEN 中不存在优先级更高的节点。
     *
     * @return 起点到目标的最小代价；不可达时为正无穷。
     */
    public double computeShortestPath() {

        checkInitialized();

        expandedCount = 0;

        while (topKey().compareTo(calculateKey(goal)) < 0
                ||
                !goal.isConsistent()
        ) {

            // 获取优先级最小的节点
            Node u = pollNode();

            expandedCount++;
            totalExpandedCount++;

            if (debug) {
                System.out.printf(
                        "处理节点 %s, g=%s, rhs=%s%n",
                        u.id, u.g, u.rhs
                );
            }

            // g > rhs 表示发现了更便宜的路径；反之，已保存的路径代价可能失效。
            if (u.g > u.rhs) {

                // ==========================
                // 情况一：过一致
                // ==========================

                u.g = u.rhs;

                if (debug) {
                    System.out.printf(
                            "  过一致：g(%s) = %s%n",
                            u.id, u.g
                    );
                }

                // g 值发生变化
                // 通知所有后继节点
                for (Edge edge : u.outgoing) {
                    updateVertex(edge.to);
                }

            } else {

                // ==========================
                // 情况二：欠一致
                // ==========================

                // 原来的低代价失效
                u.g = INF;

                if (debug) {
                    System.out.printf(
                            "  欠一致：g(%s) = INF%n",
                            u.id
                    );
                }

                // 重新检查当前节点
                updateVertex(u);

                // 将失效状态向后传播
                for (Edge edge : u.outgoing) {
                    updateVertex(edge.to);
                }
            }

            if (debug) {
                printOpenQueue();
            }
        }

        return goal.g;
    }

    // ========================================
    // 11. 动态更新道路权重
    // ========================================

    /**
     * 更新已有有向边的代价并标记受影响的目标节点；调用方需随后执行搜索修复。
     */
    public void updateEdgeCost(
            String fromId,
            String toId,
            double newCost) {

        checkInitialized();
        validateCost(newCost);

        Node from = getNode(fromId);
        Node to = getNode(toId);

        Edge target = null;

        for (Edge edge : from.outgoing) {

            if (edge.to == to) {
                target = edge;
                break;
            }
        }

        if (target == null) {
            throw new IllegalArgumentException(
                    "道路不存在：" +
                            fromId + " -> " + toId
            );
        }

        // 保证边权变化后启发式仍然一致
        validateHeuristic(target, newCost);

        double oldCost = target.cost;

        if (Double.compare(oldCost, newCost) == 0) {
            return;
        }

        target.cost = newCost;

        if (debug) {
            System.out.printf(
                    "%n道路更新 %s -> %s：%s -> %s%n",
                    fromId, toId, oldCost, newCost
            );
        }

        // 该边直接参与目标节点的 rhs 计算；其他受影响节点将在后续搜索中逐步传播。
        updateVertex(to);
    }

    // ========================================
    // 12. 道路封闭和恢复
    // ========================================

    /**
     * 以正无穷表示有向边不可通行，反方向道路不受影响。
     */
    public void closeEdge(
            String fromId,
            String toId) {

        updateEdgeCost(fromId, toId, INF);
    }

    /**
     * 以有限的正权重恢复有向边；恢复后仍须满足启发式一致性。
     */
    public void reopenEdge(
            String fromId,
            String toId,
            double cost) {

        if (!Double.isFinite(cost)) {
            throw new IllegalArgumentException(
                    "恢复通行的权重必须为有限值"
            );
        }

        updateEdgeCost(fromId, toId, cost);
    }

    // ========================================
    // 13. 提取最短路径
    // ========================================

    /**
     * 从目标沿最优前驱回溯，返回包含起终点的节点序列。
     * 搜索尚未修复时抛出异常；目标不可达时返回空列表。
     */
    public List<String> getShortestPath() {

        checkInitialized();

        // 防止道路变化后尚未执行修复
        if (topKey().compareTo(calculateKey(goal)) < 0
                ||
                !goal.isConsistent()
        ) {
            throw new IllegalStateException(
                    "请先执行 computeShortestPath()"
            );
        }

        if (!Double.isFinite(goal.g)) {
            return Collections.emptyList();
        }

        LinkedList<String> path =
                new LinkedList<>();

        Set<Node> visited = new HashSet<>();

        Node current = goal;

        path.addFirst(current.id);

        // 从目标节点向前驱节点回溯
        while (current != start) {

            if (!visited.add(current)) {
                throw new IllegalStateException(
                        "路径回溯出现循环"
                );
            }

            Node bestPred = null;

            double bestCost = INF;

            // 选择使 g(前驱) + 边权最小的入边；严格正权重有助于回溯时避免环。
            for (Edge edge : current.incoming) {

                double candidate =
                        edge.from.g + edge.cost;

                if (candidate < bestCost) {

                    bestCost = candidate;
                    bestPred = edge.from;
                }
            }

            if (bestPred == null ||
                    !Double.isFinite(bestCost)) {

                throw new IllegalStateException(
                        "无法回溯有效路径"
                );
            }

            current = bestPred;

            path.addFirst(current.id);
        }

        return path;
    }

    // ========================================
    // 14. 启发式函数检查
    // ========================================

    private void validateHeuristic(
            Edge edge,
            double cost) {

        // 一致性条件：
        // h(u) <= c(u,v) + h(v)
        if (edge.from.h > cost + edge.to.h) {

            throw new IllegalArgumentException(
                    "道路权重不满足启发式一致性：" +
                            edge.from.id + " -> " +
                            edge.to.id
            );
        }
    }

    private void checkInitialized() {

        if (!initialized) {
            throw new IllegalStateException(
                    "请先初始化算法"
            );
        }
    }

    private void checkNotInitialized() {

        if (initialized) {
            throw new IllegalStateException(
                    "初始化后不允许直接修改路网拓扑"
            );
        }
    }

    // ========================================
    // 15. 调试和统计
    // ========================================

    public void setDebug(boolean debug) {
        this.debug = debug;
    }

    /**
     * 返回最近一次 computeShortestPath 中出队处理的节点数。
     */
    public int getExpandedCount() {
        return expandedCount;
    }

    /**
     * 返回自最近一次 initialize 以来累计处理的节点数。
     */
    public long getTotalExpandedCount() {
        return totalExpandedCount;
    }

    public void printOpenQueue() {

        System.out.print("  OPEN: ");

        for (QueueEntry entry : open) {

            System.out.print(
                    entry.node.id +
                            entry.key + " "
            );
        }

        System.out.println();
    }

    public void printNodeStates() {

        System.out.println(
                "\n========== 节点状态 =========="
        );

        System.out.printf(
                "%-8s %-12s %-12s %-8s %-15s%n",
                "Node", "g", "rhs", "h", "State"
        );

        for (Node node : nodes.values()) {

            String state;

            if (node.isConsistent()) {
                state = "Consistent";
            } else if (node.g > node.rhs) {
                state = "Overconsistent";
            } else {
                state = "Underconsistent";
            }

            System.out.printf(
                    "%-8s %-12s %-12s %-8s %-15s%n",
                    node.id,
                    node.g,
                    node.rhs,
                    node.h,
                    state
            );
        }
    }

    private static void printResult(
            LifelongPlanningAStar planner) {

        double cost = planner.computeShortestPath();

        List<String> path =
                planner.getShortestPath();

        if (path.isEmpty()) {

            System.out.println("目标不可达");

        } else {

            System.out.println(
                    "最短路径：" +
                            String.join(" -> ", path)
            );

            System.out.println(
                    "路径成本：" + cost
            );
        }

        System.out.println(
                "本轮扩展次数：" +
                        planner.getExpandedCount()
        );

        System.out.println(
                "累计扩展次数：" +
                        planner.getTotalExpandedCount()
        );

        planner.printNodeStates();
    }

    // ========================================
    // 16. 测试入口
    // ========================================

    public static void main(String[] args) {

        LifelongPlanningAStar planner =
                new LifelongPlanningAStar();

        // 初始路网：箭头表示有向道路，数字表示通行成本；括号内为节点的启发值 h。
        //
        //   S(30) --10--> A(20) --10--> B(10) --10--> G(0)
        //   S(30) --15--> C(30) --15--> D(15) --15--> G(0)
        //                 A(20) --10--> C(30)
        //                 D(15) --10--> B(10)
        //
        // 后续场景会修改 A -> B、S -> C 的成本；图中为修改前的值。
        // 创建港口道路节点
        // 第二个参数为启发式函数 h
        planner.addNode("S", 30);
        planner.addNode("A", 20);
        planner.addNode("B", 10);
        planner.addNode("C", 30);
        planner.addNode("D", 15);
        planner.addNode("G", 0);

        // 主干道路
        planner.addEdge("S", "A", 10);
        planner.addEdge("A", "B", 10);
        planner.addEdge("B", "G", 10);

        // 备用道路
        planner.addEdge("S", "C", 15);
        planner.addEdge("C", "D", 15);
        planner.addEdge("D", "G", 15);

        // 连接道路
        planner.addEdge("A", "C", 10);
        planner.addEdge("D", "B", 10);

        // 只初始化一次
        planner.initialize("S", "G");

        // 场景一：初始路径规划
        System.out.println(
                "\n===== 第一次路径规划 ====="
        );

        printResult(planner);

        // 场景二：A -> B 道路拥堵
        System.out.println(
                "\n===== 道路发生拥堵 ====="
        );

        planner.updateEdgeCost("A", "B", 40);

        printResult(planner);

        // 场景三：A -> B 道路完全封闭
        System.out.println(
                "\n===== 道路发生封闭 ====="
        );

        planner.closeEdge("A", "B");

        printResult(planner);

        // 场景四：道路恢复
        System.out.println(
                "\n===== 道路恢复通行 ====="
        );

        planner.reopenEdge("A", "B", 10);

        printResult(planner);

        // 场景五：多条道路同时发生变化
        System.out.println(
                "\n===== 批量更新道路 ====="
        );

        planner.updateEdgeCost("A", "B", 30);
        planner.updateEdgeCost("S", "C", 20);

        // 所有道路更新完成后统一修复
        printResult(planner);
    }
}
