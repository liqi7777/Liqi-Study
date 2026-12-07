package com.jz.test.redistest.PathAlgorithm;

/**
 * @author liqi
 * create  2026/12/2 10:25
 */

import java.util.*;

/**
 * TD-A*：分时速度积分，时间秒、距离米、速度米/秒。
 */

/**
 * 时变速度 A* 示例。时间为秒、距离为米、速度为米/秒，坐标也使用米。
 * 道路速度按时间分段，跨越分段边界时逐段累计行驶距离；区间外使用默认速度。
 * 正速度及统一的时间速度曲线使先进入道路的车辆不会被后进入的车辆超越，满足 FIFO。
 * 直线距离除以全局速度上界作为剩余耗时下界；道路长度及各速度必须满足相应约束。
 * 搜索保留每个节点的最早到达时刻，不可达时返回空路径和正无穷到达时间。
 */
public class TimeDependentSpeedAStar {
    // 所有道路速度的上界，用于将直线距离转换为不会高估的剩余时间。
    private final double maxSpeed;
    // 按节点编号保存坐标，供距离计算和节点校验使用。
    private final Map<String, Node> nodes = new HashMap<>();
    // 邻接表按起点保存有向出边；没有出边的节点也有空列表。
    private final Map<String, List<Edge>> graph = new HashMap<>();

    public TimeDependentSpeedAStar(double maxSpeed) {
        if (!Double.isFinite(maxSpeed) || maxSpeed <= 0)
            throw new IllegalArgumentException("最大速度非法");
        // 保存经过校验的全局速度上界。
        this.maxSpeed = maxSpeed;
    }

    static class Node {
        // 平面坐标，单位为米。
        final double x, y;

        Node(double x, double y) {
            this.x = x;
            this.y = y;
        }
    }

    /**
     * 左闭右开 [start, end)，其他时间使用默认速度。
     */
    public static class SpeedPeriod {
        // 该速度生效的起止时刻以及区间内的速度。
        final double start, end, speed;

        public SpeedPeriod(double start, double end, double speed) {
            if (!Double.isFinite(start) || !Double.isFinite(end)
                    || start >= end || !Double.isFinite(speed) || speed <= 0)
                throw new IllegalArgumentException("速度区间非法");
            this.start = start;
            this.end = end;
            this.speed = speed;
        }
    }

    public static class Edge {
        // 有向道路的终点编号。
        final String to;
        // 道路总长度及不在任何分时区间时采用的速度。
        final double length, defaultSpeed;
        // 按开始时间排序、互不重叠且不可修改的速度区间。
        final List<SpeedPeriod> periods;

        Edge(String to, double length, double defaultSpeed, SpeedPeriod... periods) {
            if (!Double.isFinite(length) || length <= 0
                    || !Double.isFinite(defaultSpeed) || defaultSpeed <= 0)
                throw new IllegalArgumentException("道路长度或速度非法");
            this.to = to;
            this.length = length;
            this.defaultSpeed = defaultSpeed;
            // 复制调用方传入的数组，避免排序和后续修改影响外部数据。
            List<SpeedPeriod> sorted = new ArrayList<>(Arrays.asList(periods));
            // 按起点排序，后续只需比较相邻区间即可发现重叠。
            sorted.sort(Comparator.comparingDouble(p -> p.start));
            for (int i = 1; i < sorted.size(); i++) {
                if (sorted.get(i).start < sorted.get(i - 1).end)
                    throw new IllegalArgumentException("速度区间不能重叠");
            }
            this.periods = Collections.unmodifiableList(sorted);
        }

        /**
         * 分时速度积分：跨越速度变化点，直到走完整条道路。
         */
        public double getTravelTime(double enterTime) {
            if (!Double.isFinite(enterTime)) {
                throw new IllegalArgumentException("进入时间非法");
            }
            // remaining 是尚未走完的距离，now 是模拟行驶过程中的当前时刻。
            double remaining = length;
            double now = enterTime;
            // 从第一个速度区间开始向后扫描，已经结束的区间不必再次检查。
            int index = 0;
            while (remaining > 0) {
                // 跳过已经结束的速度区间
                while (index < periods.size() && now >= periods.get(index).end) {
                    index++;
                }
                // 默认认为当前不在分时区间内，下一次变化之前使用默认速度。
                double speed = defaultSpeed;
                double nextChange = Double.POSITIVE_INFINITY;
                if (index < periods.size()) {
                    SpeedPeriod p = periods.get(index);
                    // 当前位于下个区间之前的空档；否则当前位于该区间内部。
                    if (now < p.start) {
                        nextChange = p.start;
                    } else {
                        speed = p.speed;
                        nextChange = p.end;
                    }
                }
                // 只在当前速度保持不变的时间内行驶；走不完则扣除已行距离并进入下一段。
                double availableTime = nextChange - now;
                // 如果当前速度一直保持，完成剩余路程需要的时间。
                double requiredTime = remaining / speed;
                // 能在下一次速度变化前走完全程时，直接返回累计耗时。
                if (requiredTime <= availableTime) {
                    return (now - enterTime) + requiredTime;
                }
                // 当前分段内无法到达终点，扣除本段走过的距离并跳到变化时刻。
                remaining -= speed * availableTime;
                now = nextChange;
            }
            return now - enterTime;
        }
    }

    static class SearchNode {
        final String id;
        // 到达时刻、起点至此已用时间、剩余时间下界及两者之和。
        final double arrivalTime, g, h, f;

        SearchNode(String id, double arrivalTime, double departureTime, double h) {
            this.id = id;
            this.arrivalTime = arrivalTime;
            this.g = arrivalTime - departureTime;
            this.h = h;
            this.f = g + h;
        }
    }

    public static class PathResult {
        // 从起点到终点的节点序列；不可达时为空。
        final List<String> path;
        // 出发时刻、到达时刻和两者之差；不可达时后两者为正无穷。
        final double departureTime, arrivalTime, totalTravelTime;
        // 从队列取出的有效搜索记录数量，包含取出的终点。
        final int expandedCount;

        PathResult(List<String> path, double departureTime, double arrivalTime, int count) {
            this.path = Collections.unmodifiableList(new ArrayList<>(path));
            this.departureTime = departureTime;
            this.arrivalTime = arrivalTime;
            this.totalTravelTime = arrivalTime - departureTime;
            this.expandedCount = count;
        }

        public String toString() {
            return String.format(Locale.ROOT, "路径=%s, 出发=%.1f, 到达=%.1f, 耗时=%.1f秒, 搜索次数=%d",
                    path, departureTime, arrivalTime, totalTravelTime, expandedCount);
        }
    }

    public void addNode(String id, double x, double y) {
        if (id == null || nodes.containsKey(id) || !Double.isFinite(x) || !Double.isFinite(y))
            throw new IllegalArgumentException("节点非法或重复");
        nodes.put(id, new Node(x, y));
        graph.put(id, new ArrayList<>());
    }

    public void addEdge(String from, String to, double length, double defaultSpeed,
                        SpeedPeriod... periods) {
        if (!nodes.containsKey(from) || !nodes.containsKey(to))
            throw new IllegalArgumentException("节点不存在");
        // 创建道路时先校验长度、速度和分时区间，并按时间排序。
        Edge edge = new Edge(to, length, defaultSpeed, periods);
        // 保证直线距离 / 速度上界确实是道路通行时间的下界。
        if (length < distance(from, to) || defaultSpeed > maxSpeed)
            throw new IllegalArgumentException("道路长度或速度不满足启发函数约束");
        for (SpeedPeriod p : edge.periods)
            if (p.speed > maxSpeed) throw new IllegalArgumentException("分时速度超过速度上界");
        graph.get(from).add(edge);
    }

    private double distance(String from, String to) {
        Node a = nodes.get(from), b = nodes.get(to);
        return Math.hypot(a.x - b.x, a.y - b.y);
    }

    private double heuristic(String from, String target) {
        // 假设沿直线以最高速度行驶，得到乐观的剩余时间估计。
        return distance(from, target) / maxSpeed;
    }

    public PathResult shortestPath(String start, String target, double departureTime) {
        if (!nodes.containsKey(start) || !nodes.containsKey(target) || !Double.isFinite(departureTime))
            throw new IllegalArgumentException("起终点或时间非法");
        // 每个节点目前发现的最早到达时刻；FIFO 前提使较晚到达无需保留。
        Map<String, Double> arrivalTimes = new HashMap<>();
        // 每次改善到达时刻时记录前驱，用于找到终点后反向还原路径。
        Map<String, String> prev = new HashMap<>();
        // 优先扩展预计总耗时 f 最小的记录；相同时优先较接近终点的记录。
        PriorityQueue<SearchNode> openSet = new PriorityQueue<>(
                Comparator.comparingDouble((SearchNode n) -> n.f).thenComparingDouble(n -> n.h));
        // 搜索从出发时刻抵达起点开始，此时累计耗时为零。
        arrivalTimes.put(start, departureTime);
        openSet.offer(new SearchNode(start, departureTime, departureTime, heuristic(start, target)));
        int count = 0;
        while (!openSet.isEmpty()) {
            SearchNode current = openSet.poll();
            // 同一节点可能重复入队，较晚到达的旧记录不再参与扩展。
            if (current.arrivalTime > arrivalTimes.get(current.id)) continue;
            count++;
            // 终点的有效记录出队时，根据前驱链从终点向起点还原。
            if (current.id.equals(target)) {
                LinkedList<String> path = new LinkedList<>();
                for (String p = target; p != null; p = prev.get(p)) path.addFirst(p);
                return new PathResult(path, departureTime, current.arrivalTime, count);
            }
            for (Edge edge : graph.get(current.id)) {
                // 本实现不等待：到达当前节点后立即进入出边。
                double enterTime = current.arrivalTime;
                // 根据实际进入时间积分分时速度，得到整条道路的通行耗时。
                double travelTime = edge.getTravelTime(enterTime);
                double newArrival = enterTime + travelTime;
                if (!Double.isFinite(newArrival)) throw new ArithmeticException("到达时间溢出");
                // 松弛：仅当新路线更早到达时更新记录、前驱并重新入队。
                if (newArrival < arrivalTimes.getOrDefault(edge.to, Double.POSITIVE_INFINITY)) {
                    arrivalTimes.put(edge.to, newArrival);
                    prev.put(edge.to, current.id);
                    openSet.offer(new SearchNode(edge.to, newArrival, departureTime, heuristic(edge.to, target)));
                }
            }
        }
        // 队列耗尽仍未到达终点，返回空路径及正无穷到达时刻。
        return new PathResult(Collections.emptyList(), departureTime, Double.POSITIVE_INFINITY, count);
    }

    private static void check(boolean ok) {
        if (!ok) throw new AssertionError("测试失败");
    }

    public static void main(String[] args) {
        // 独立测试：300 米道路，60~180 秒期间拥堵
        Edge demo = new Edge("D", 300, 5, new SpeedPeriod(60, 180, 2));
        for (double t : new double[]{30, 179, 180}) {
            double cost = demo.getTravelTime(t);
            System.out.printf(Locale.ROOT, "进入=%.1f, 耗时=%.1f, 到达=%.1f%n", t, cost, t + cost);
        }
        check(Math.abs(demo.getTravelTime(30) - 105) < 1e-9);
        double last = Double.NEGATIVE_INFINITY;
        for (int i = 0; i <= 4000; i++) {
            double t = i / 10.0, arrival = t + demo.getTravelTime(t);
            check(arrival + 1e-9 >= last);
            last = arrival;
        }
        System.out.println("FIFO 采样测试通过（0~400秒，步长0.1秒）");

        TimeDependentSpeedAStar aStar = new TimeDependentSpeedAStar(5);
        aStar.addNode("A", 0, 0);
        aStar.addNode("B", 300, 0);
        aStar.addNode("C", 300, -200);
        aStar.addNode("D", 500, 0);
        aStar.addEdge("A", "B", 300, 5);
        aStar.addEdge("A", "C", 400, 5);
        aStar.addEdge("C", "D", 400, 5);
        aStar.addEdge("B", "D", 200, 5, new SpeedPeriod(36060, 36180, 1));
        for (double t : new double[]{35940, 36000, 36120}) {
            PathResult result = aStar.shortestPath("A", "D", t);
            System.out.println(result);
        }
        check(aStar.shortestPath("A", "D", 35940).totalTravelTime == 100);
        check(aStar.shortestPath("A", "D", 36000).totalTravelTime == 160);
        check(aStar.shortestPath("A", "D", 36120).totalTravelTime == 100);
        check(aStar.shortestPath("A", "A", 36000).totalTravelTime == 0);
        check(aStar.shortestPath("D", "A", 36000).path.isEmpty());
        if (args.length > 0 && "--interactive".equals(args[0])) {
            Scanner scanner = new Scanner(System.in);
            System.out.println("输入出发时间（当天秒数，如36000），输入q退出：");
            while (scanner.hasNext()) {
                if (!scanner.hasNextDouble()) break;
                double t = scanner.nextDouble();
                try {
                    System.out.println(aStar.shortestPath("A", "D", t));
                } catch (IllegalArgumentException e) {
                    System.out.println(e.getMessage());
                }
            }
        }
    }
}
