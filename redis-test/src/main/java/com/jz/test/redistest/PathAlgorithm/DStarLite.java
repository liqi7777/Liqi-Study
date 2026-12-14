package com.jz.test.redistest.PathAlgorithm;

import java.util.*;

/**
 * @author liqi
 * create  2026/12/11 14:01
 */

/**
 * D* Lite 增量路径规划算法
 * <p>
 * 业务背景：智慧港口车辆动态路径规划
 * <p>
 * 支持：
 * 1. 有向带权图
 * 2. 车辆起点不断移动
 * 3. 道路拥堵、封闭、恢复
 * 4. 增量路径修复
 * 5. 最优后继节点维护
 * 6. 搜索过程和扩展次数统计
 * <p>
 * 先建图，再初始化起点和目标并调用 computeShortestPath；道路变化后重新修复。
 * 搜索从目标反向传播，车辆移动时复用已有 g、rhs 和队列状态。
 * 坐标单位为米、成本单位为秒；边成本必须不小于端点直线距离除以速度上界。
 * 兼容 JDK 8 / JDK 17
 */
public class DStarLite {

    private static final double INF =
            Double.POSITIVE_INFINITY;

    // 全局最大行驶速度，单位 m/s
    private final double maxSpeed;

    // 路网节点
    private final Map<String, Node> nodes =
            new LinkedHashMap<>();

    // 按照 Key 排序的 OPEN 队列
    private final NavigableSet<QueueEntry> open =
            new TreeSet<>();

    // 节点对应的队列记录
    private final Map<Node, QueueEntry> openIndex =
            new HashMap<>();

    // 车辆当前位置
    private Node start;

    // 固定目标节点
    private Node goal;

    // 起点移动修正量
    private double km = 0;

    // 本轮节点扩展次数
    private int expandedCount;

    // 本轮旧 Key 更新次数
    private int rekeyCount;

    // 累计节点扩展次数
    private long totalExpandedCount;

    // 标记是否已指定起终点；初始化后不再允许修改拓扑。
    private boolean initialized = false;

    // 控制搜索和道路更新时是否打印中间过程。
    private boolean debug = true;

    public DStarLite(double maxSpeed) {

        if (!Double.isFinite(maxSpeed)
                || maxSpeed <= 0) {

            throw new IllegalArgumentException(
                    "最大速度必须为有限正数"
            );
        }

        // 保存速度上界，后续用于计算时间的启发式下界。
        this.maxSpeed = maxSpeed;
    }

    // ========================================
    // 1. 节点定义
    // ========================================

    private static class Node {

        final String id;

        // 平面坐标，单位：米
        final double x;
        final double y;

        // g：当前保存的从该节点到目标的路径代价；无穷表示尚未发现有限路径。
        double g = INF;

        // rhs：根据各后继的 g 和出边成本计算的一步前瞻值；目标的 rhs 固定为 0。
        double rhs = INF;

        // rhs 对应的最优后继节点
        Node next;

        // 入边：用于查询前驱节点
        final List<Edge> incoming =
                new ArrayList<>();

        // 出边：用于查询后继节点
        final List<Edge> outgoing =
                new ArrayList<>();

        Node(String id, double x, double y) {

            this.id = id;
            this.x = x;
            this.y = y;
        }

        // g 与 rhs 完全相等时局部一致，否则需要进入 OPEN 等待修复。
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

        // 当前通行成本，单位：秒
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

            // 双关键字按字典序排序，先比较 k1，再比较 k2。
            int result =
                    Double.compare(k1, other.k1);

            if (result != 0) {

                return result;
            }

            return Double.compare(k2, other.k2);
        }

        @Override
        public String toString() {

            return String.format(
                    Locale.ROOT,
                    "[%.3f, %.3f]",
                    k1, k2
            );
        }
    }

    // ========================================
    // 4. 优先队列记录
    // ========================================

    private static class QueueEntry
            implements Comparable<QueueEntry> {

        final Node node;

        // 保存入队时的历史 Key
        final Key key;

        QueueEntry(Node node, Key key) {

            this.node = node;
            this.key = key;
        }

        @Override
        public int compareTo(QueueEntry other) {

            int result =
                    key.compareTo(other.key);

            if (result != 0) {

                return result;
            }

            // 相同 Key 使用唯一节点 ID 区分，避免 TreeSet 把不同节点当作同一个元素。
            return node.id.compareTo(
                    other.node.id
            );
        }
    }

    // ========================================
    // 5. 构建有向路网
    // ========================================

    public void addNode(
            String id,
            double x,
            double y) {

        // 建图阶段才允许添加节点，避免破坏已建立的搜索状态。
        checkNotInitialized();

        if (id == null || id.isEmpty()
                || !Double.isFinite(x)
                || !Double.isFinite(y)) {

            throw new IllegalArgumentException(
                    "节点参数不合法"
            );
        }

        if (nodes.containsKey(id)) {

            throw new IllegalArgumentException(
                    "节点已存在：" + id
            );
        }

        nodes.put(id, new Node(id, x, y));
    }

    public void addEdge(
            String fromId,
            String toId,
            double cost) {

        checkNotInitialized();

        Node from = getNode(fromId);
        Node to = getNode(toId);

        validateCost(from, to, cost);

        for (Edge edge : from.outgoing) {

            if (edge.to == to) {

                throw new IllegalArgumentException(
                        "道路已存在：" +
                                fromId + " -> " + toId
                );
            }
        }

        // 同一条有向边同时登记在起点出边和终点入边中，便于双向查找。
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

    private Edge getEdge(
            String fromId,
            String toId) {

        Node from = getNode(fromId);
        Node to = getNode(toId);

        for (Edge edge : from.outgoing) {

            if (edge.to == to) {

                return edge;
            }
        }

        throw new IllegalArgumentException(
                "道路不存在：" +
                        fromId + " -> " + toId
        );
    }

    // ========================================
    // 6. 启发式函数
    // ========================================

    private double heuristic(Node a, Node b) {

        // 直线距离 / 全局最大行驶速度
        return Math.hypot(
                a.x - b.x,
                a.y - b.y
        ) / maxSpeed;
    }

    private void validateCost(
            Node from,
            Node to,
            double cost) {

        // 允许正无穷大表示道路封闭
        if (Double.isNaN(cost) || cost <= 0) {

            throw new IllegalArgumentException(
                    "道路权重必须大于 0"
            );
        }

        // 道路实际成本不能低于启发式下界
        // 该约束保证直线距离 / 最大速度不会高估该边的通行时间。
        double lowerBound = heuristic(from, to);

        if (cost < lowerBound) {

            throw new IllegalArgumentException(
                    "道路权重小于理论最短通行时间：" +
                            from.id + " -> " + to.id +
                            ", lowerBound=" + lowerBound
            );
        }
    }

    // ========================================
    // 7. 初始化
    // ========================================

    /**
     * 指定当前位置和固定目标，清空旧搜索结果与统计，从目标开始反向搜索。
     */
    public void initialize(
            String startId,
            String goalId) {

        this.start = getNode(startId);
        this.goal = getNode(goalId);

        // 清空队列及其索引，两者必须始终同步。
        open.clear();
        openIndex.clear();

        km = 0;

        expandedCount = 0;
        rekeyCount = 0;
        totalExpandedCount = 0;

        // 将所有节点恢复为未知代价，并清除上次保存的最优后继。
        for (Node node : nodes.values()) {

            node.g = INF;

            node.rhs = INF;

            node.next = null;
        }

        // 与 LPA* 不同：
        // D* Lite 从目标节点开始搜索
        goal.rhs = 0;

        insertIntoQueue(goal);

        initialized = true;
    }

    // ========================================
    // 8. CalculateKey
    // ========================================

    private Key calculateKey(Node node) {

        // Key = [min(g,rhs) + h(start,node) + km, min(g,rhs)]。
        double min = Math.min(
                node.g,
                node.rhs
        );

        double k1 = min
                + heuristic(start, node)
                + km;

        double k2 = min;

        return new Key(k1, k2);
    }

    // ========================================
    // 9. OPEN 队列管理
    // ========================================

    private void insertIntoQueue(Node node) {

        // 先移除旧 Key 快照，再插入新记录，避免破坏有序集合的排序。
        removeFromQueue(node);

        QueueEntry entry = new QueueEntry(
                node,
                calculateKey(node)
        );

        open.add(entry);

        openIndex.put(node, entry);
    }

    private void removeFromQueue(Node node) {

        QueueEntry entry =
                openIndex.remove(node);

        if (entry != null) {

            open.remove(entry);
        }
    }

    private QueueEntry pollEntry() {

        // 取出字典序最小的记录，随后同步删除索引。
        QueueEntry entry = open.pollFirst();

        if (entry == null) {

            throw new IllegalStateException(
                    "OPEN 队列为空"
            );
        }

        openIndex.remove(entry.node);

        return entry;
    }

    private Key topKey() {

        // 空队列的顶部视为无穷大，便于与起点 Key 统一比较。
        if (open.isEmpty()) {

            return new Key(INF, INF);
        }

        return open.first().key;
    }

    // ========================================
    // 10. UpdateVertex
    // ========================================

    private void updateVertex(Node node) {

        // 目标的 rhs 始终为 0；其他节点从出边重新计算到目标的候选代价。
        if (node != goal) {

            double minRhs = INF;

            Node bestNext = null;

            // 注意：
            // D* Lite 遍历后继节点
            for (Edge edge : node.outgoing) {

                // 通过此后继的总成本 = 当前边成本 + 后继到目标的已保存成本。
                double candidate =
                        edge.cost + edge.to.g;

                if (candidate < minRhs) {

                    minRhs = candidate;

                    bestNext = edge.to;
                }
            }

            // 保存最小候选值及其后继；没有有限候选时保留无穷和 null。
            node.rhs = minRhs;

            // 维护最优后继节点
            node.next = bestNext;
        }

        removeFromQueue(node);

        // 只有 g 和 rhs 不一致的节点需要等待搜索处理。
        if (!node.isConsistent()) {

            insertIntoQueue(node);
        }
    }

    // ========================================
    // 11. 判断当前路径是否需要修复
    // ========================================

    private boolean needsRepair() {

        // 只要存在比起点更紧急的节点，或起点自身不一致，就需要继续修复。
        return topKey().compareTo(
                calculateKey(start)
        ) < 0
                || !start.isConsistent();
    }

    // ========================================
    // 12. ComputeShortestPath
    // ========================================

    /**
     * 修复当前起点所需的最短路径，返回剩余成本；不可达时返回正无穷。
     */
    public double computeShortestPath() {

        checkInitialized();

        // 每次调用独立统计实际扩展和因起点移动而重新入队的次数。
        expandedCount = 0;

        rekeyCount = 0;

        while (needsRepair()) {

            // 获取 OPEN 中 Key 最小的记录
            QueueEntry entry = pollEntry();

            Node u = entry.node;

            // 入队时保存的 Key
            Key oldKey = entry.key;

            // 当前起点下重新计算的 Key
            Key newKey = calculateKey(u);

            // =================================
            // 情况一：旧 Key 已经过期
            // =================================

            // 起点移动后历史 Key 可能偏小；先更新队列优先级，不算节点扩展。
            if (oldKey.compareTo(newKey) < 0) {

                rekeyCount++;

                if (debug) {

                    System.out.printf(
                            "%s 的 Key 过期：%s -> %s%n",
                            u.id,
                            oldKey,
                            newKey
                    );
                }

                // 使用新的 Key 重新入队
                insertIntoQueue(u);

                continue;
            }

            expandedCount++;

            totalExpandedCount++;

            if (debug) {

                System.out.printf(
                        "处理节点 %s, g=%s, rhs=%s%n",
                        u.id,
                        u.g,
                        u.rhs
                );
            }

            // =================================
            // 情况二：过一致节点
            // =================================

            // 发现更便宜的后继路线：接受 rhs，并通知依赖该节点的前驱。
            if (u.g > u.rhs) {

                u.g = u.rhs;

                if (debug) {

                    System.out.printf(
                            "  过一致：g(%s) = %s%n",
                            u.id,
                            u.g
                    );
                }

                // 与 LPA* 不同：
                // 通知所有前驱节点
                for (Edge edge : u.incoming) {

                    updateVertex(edge.from);
                }

            } else {

                // =============================
                // 情况三：欠一致节点
                // =============================

                // 原有代价可能不再有效，先设为无穷，再重新评估自身及前驱。
                u.g = INF;

                if (debug) {

                    System.out.printf(
                            "  欠一致：g(%s) = INF%n",
                            u.id
                    );
                }

                // 重新检查当前节点
                updateVertex(u);

                // 将旧代价失效的影响向前传播
                for (Edge edge : u.incoming) {

                    updateVertex(edge.from);
                }
            }

            if (debug) {

                printOpenQueue();
            }
        }

        // 当前车辆位置到目标的最短路径成本
        return start.g;
    }

    // ========================================
    // 13. 动态修改道路权重
    // ========================================

    /**
     * 修改已有有向道路的成本；可连续修改多条边，再统一调用搜索修复。
     */
    public void updateEdgeCost(
            String fromId,
            String toId,
            double newCost) {

        checkInitialized();

        Edge edge = getEdge(fromId, toId);

        validateCost(
                edge.from,
                edge.to,
                newCost
        );

        double oldCost = edge.cost;

        if (Double.compare(
                oldCost, newCost) == 0) {

            return;
        }

        // 修改共享的边对象，起点出边和终点入边看到的是同一个新成本。
        edge.cost = newCost;

        if (debug) {

            System.out.printf(
                    "%n道路更新 %s -> %s: %s -> %s%n",
                    fromId,
                    toId,
                    oldCost,
                    newCost
            );
        }

        // 关键区别：
        // LPA* 更新 edge.to
        // D* Lite 更新 edge.from
        updateVertex(edge.from);
    }

    /**
     * 用正无穷表示该方向的道路封闭。
     */
    public void closeEdge(
            String fromId,
            String toId) {

        updateEdgeCost(fromId, toId, INF);
    }

    /**
     * 以有限正成本恢复该方向的道路，并重新检查速度下界。
     */
    public void reopenEdge(
            String fromId,
            String toId,
            double cost) {

        if (!Double.isFinite(cost)) {

            throw new IllegalArgumentException(
                    "恢复道路的权重必须为有限值"
            );
        }

        updateEdgeCost(fromId, toId, cost);
    }

    // ========================================
    // 14. MoveStart：更新车辆当前位置
    // ========================================

    /**
     * 更新当前位置并累加 Key 修正量；该方法不检查车辆是否沿道路移动。
     */
    public void moveStart(String newStartId) {

        checkInitialized();

        Node newStart = getNode(newStartId);

        if (newStart == start) {

            return;
        }

        Node oldStart = start;

        // 增加启发式修正量
        // 累加移动前后起点的启发距离，旧队列记录在出队时按需更新。
        km += heuristic(oldStart, newStart);

        // 更新车辆当前位置
        start = newStart;

        if (debug) {

            System.out.printf(
                    "%n车辆移动：%s -> %s, km=%.3f%n",
                    oldStart.id,
                    start.id,
                    km
            );
        }

        // 注意：
        // 不清空 g、rhs、OPEN
        // 不重新初始化
        // 不重新计算 OPEN 中所有 Key
    }

    // ========================================
    // 15. 沿着最优路径前进一步
    // ========================================

    /**
     * 沿当前最优后继移动一步；已到目标或目标不可达时返回 false。
     */
    public boolean moveOneStep() {

        checkInitialized();

        // 先确保当前剩余路径有效
        if (needsRepair()) {

            computeShortestPath();
        }

        if (start == goal) {

            return false;
        }

        if (!Double.isFinite(start.g)) {

            return false;
        }

        Node next = start.next;

        if (next == null) {

            throw new IllegalStateException(
                    "无法获取最优后继节点"
            );
        }

        // 模拟车辆沿最优路径行驶
        moveStart(next.id);

        return true;
    }

    // ========================================
    // 16. 提取最短路径
    // ========================================

    /**
     * 从当前位置沿 next 正向提取路径；未修复时抛异常，不可达时返回空列表。
     */
    public List<String> getShortestPath() {

        checkInitialized();

        if (needsRepair()) {

            throw new IllegalStateException(
                    "请先执行 computeShortestPath()"
            );
        }

        if (!Double.isFinite(start.g)) {

            return Collections.emptyList();
        }

        List<String> path = new ArrayList<>();

        // 检测后继链中的环，避免数据不一致时无限循环。
        Set<Node> visited = new HashSet<>();

        Node current = start;

        // 与 LPA* 不同：
        // D* Lite 从当前位置正向提取路径
        while (current != null) {

            if (!visited.add(current)) {

                throw new IllegalStateException(
                        "路径提取出现循环"
                );
            }

            path.add(current.id);

            if (current == goal) {

                return path;
            }

            Node next = current.next;

            if (next == null) {

                break;
            }

            // 检查最优后继关系是否仍然有效
            Edge edge = getEdge(
                    current.id,
                    next.id
            );

            // 每一步都核对后继仍可通行，且其代价与当前节点保存的 g 一致。
            double candidate =
                    edge.cost + next.g;

            if (!Double.isFinite(candidate)
                    || Double.compare(
                    candidate, current.g
            ) != 0) {

                throw new IllegalStateException(
                        "路径后继关系与节点代价不一致：" +
                                current.id + " -> " + next.id
                );
            }

            current = next;
        }

        throw new IllegalStateException(
                "未能提取到目标节点"
        );
    }

    // ========================================
    // 17. 状态检查
    // ========================================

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
    // 18. 状态查询及统计
    // ========================================

    public void setDebug(boolean debug) {

        this.debug = debug;
    }

    public String getCurrentStart() {

        checkInitialized();

        return start.id;
    }

    public String getGoal() {

        checkInitialized();

        return goal.id;
    }

    public double getKm() {

        return km;
    }

    /**
     * 最近一次修复中实际扩展的节点数，不含仅更新 Key 的记录。
     */
    public int getExpandedCount() {

        return expandedCount;
    }

    /**
     * 最近一次修复中因旧 Key 过期而重新入队的次数。
     */
    public int getRekeyCount() {

        return rekeyCount;
    }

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
                "%-6s %-12s %-12s %-10s %-8s %-16s%n",
                "Node", "g", "rhs", "h",
                "Next", "State"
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
                    Locale.ROOT,
                    "%-6s %-12s %-12s %-10.3f %-8s %-16s%n",
                    node.id,
                    node.g,
                    node.rhs,
                    heuristic(start, node),
                    node.next == null
                            ? "-" : node.next.id,
                    state
            );
        }
    }

    private static void printResult(
            DStarLite planner) {

        double cost = planner.computeShortestPath();

        List<String> path = planner.getShortestPath();

        System.out.println(
                "\n当前位置：" +
                        planner.getCurrentStart()
        );

        System.out.println(
                "目标位置：" +
                        planner.getGoal()
        );

        if (path.isEmpty()) {

            System.out.println("目标不可达");

        } else {

            System.out.println(
                    "剩余最短路径：" +
                            String.join(" -> ", path)
            );

            System.out.println(
                    "剩余路径成本：" +
                            cost + " 秒"
            );
        }

        System.out.println(
                "km：" + planner.getKm()
        );

        System.out.println(
                "本轮节点扩展：" +
                        planner.getExpandedCount()
        );

        System.out.println(
                "本轮 Key 更新：" +
                        planner.getRekeyCount()
        );

        System.out.println(
                "累计节点扩展：" +
                        planner.getTotalExpandedCount()
        );

        planner.printNodeStates();
    }

    // ========================================
    // 19. 测试入口
    // ========================================

    public static void main(String[] args) {

        // 全局最大行驶速度：10 m/s
        DStarLite planner = new DStarLite(10);

        // 港口路网节点，单位：米
        planner.addNode("S", 0, 50);
        planner.addNode("A", 50, 0);
        planner.addNode("B", 100, 0);
        planner.addNode("C", 50, 100);
        planner.addNode("D", 100, 100);
        planner.addNode("G", 150, 50);

        // 主干道路
        planner.addEdge("S", "A", 10);
        planner.addEdge("A", "B", 10);
        planner.addEdge("B", "G", 10);

        // 备用道路
        planner.addEdge("S", "C", 15);
        planner.addEdge("C", "D", 15);
        planner.addEdge("D", "G", 15);

        // 连接道路
        planner.addEdge("A", "C", 15);
        planner.addEdge("B", "D", 15);
        planner.addEdge("D", "B", 15);

        // 初始化一次
        planner.initialize("S", "G");

        // ------------------------------------
        // 场景一：初始路径规划
        // ------------------------------------

        System.out.println(
                "\n===== 1. 初始路径规划 ====="
        );

        printResult(planner);

        // ------------------------------------
        // 场景二：车辆从 S 移动到 A
        // ------------------------------------

        System.out.println(
                "\n===== 2. 车辆前进一步 ====="
        );

        planner.moveOneStep();

        printResult(planner);

        // ------------------------------------
        // 场景三：A -> B 发生拥堵
        // ------------------------------------

        System.out.println(
                "\n===== 3. 道路发生拥堵 ====="
        );

        planner.updateEdgeCost("A", "B", 40);

        printResult(planner);

        // ------------------------------------
        // 场景四：A -> B 完全封闭
        // ------------------------------------

        System.out.println(
                "\n===== 4. 道路完全封闭 ====="
        );

        planner.closeEdge("A", "B");

        printResult(planner);

        // ------------------------------------
        // 场景五：道路恢复
        // ------------------------------------

        System.out.println(
                "\n===== 5. 道路恢复通行 ====="
        );

        planner.reopenEdge("A", "B", 10);

        printResult(planner);

        // ------------------------------------
        // 场景六：继续沿最优路径行驶
        // ------------------------------------

        System.out.println(
                "\n===== 6. 继续向目标行驶 ====="
        );

        while (!planner.getCurrentStart()
                .equals(planner.getGoal())) {

            if (!planner.moveOneStep()) {

                System.out.println(
                        "车辆无法继续行驶"
                );

                break;
            }

            printResult(planner);
        }

        if (planner.getCurrentStart()
                .equals(planner.getGoal())) {

            System.out.println(
                    "\n车辆已到达目标节点！"
            );
        }
    }
}
