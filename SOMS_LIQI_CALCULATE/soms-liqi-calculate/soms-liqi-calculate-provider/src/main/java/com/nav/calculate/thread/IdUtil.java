package com.nav.calculate.thread;

import cn.hutool.core.lang.Snowflake;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.RandomUtils;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.lang3.SystemUtils;

import java.net.Inet4Address;
import java.net.UnknownHostException;
import java.util.Optional;

@Slf4j
public class IdUtil extends cn.hutool.core.util.IdUtil {
    public static Snowflake sf;
    static final String UUID = "uuid";

    static {
        long workid = getWorkId();
        long dataCenterId = getDataCenterId();
        sf = cn.hutool.core.util.IdUtil.getSnowflake(workid, dataCenterId);
    }

    private static Long getWorkId() {
        try {
            String hostAddress = Inet4Address.getLocalHost().getHostAddress();
            log.info("服务ip地址:{}", hostAddress);
            int[] ints = StringUtils.toCodePoints(hostAddress);
            int sums = 0;
            for (int b : ints) {
                sums += b;
            }
            return (long) (sums % 32);
        } catch (UnknownHostException e) {
            // 如果获取失败，则使用随机数备用
            return RandomUtils.nextLong(0, 31);
        }
    }

    private static Long getDataCenterId() {
        String hostname = SystemUtils.getHostName();
        log.info("服务主机名:{}", hostname);
        int[] ints = StringUtils.toCodePoints(Optional.ofNullable(hostname).orElse("JZ"));
        int sums = 0;
        for (int i : ints) {
            sums += i;
        }
        return (long) (sums % 32);
    }
}
