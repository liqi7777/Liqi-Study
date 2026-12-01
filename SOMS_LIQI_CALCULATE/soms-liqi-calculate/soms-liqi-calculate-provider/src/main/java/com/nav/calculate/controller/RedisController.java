package com.nav.calculate.controller;


import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.bind.annotation.*;


@RestController
@RequestMapping("/navRedis")
@Api(tags = "缓存接口")
public class RedisController {

    @Autowired
    private RedisTemplate redisTemplate;

    @GetMapping("/getRedis")
    public String getRedisList(@RequestParam(required = false) String truckNo) throws Exception {
        // Object vehicle_real_time_data = redisTemplate.opsForHash().get("vehicle_real_time_data", truckNo);
        Object aa = redisTemplate.opsForValue().get("aa");
        System.out.println("success");
        return "success";
    }
}
