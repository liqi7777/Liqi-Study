package com.nav.calculate.controller;

import com.nav.calculate.entity.PO.IecsMapRegion;
import com.nav.calculate.service.IecsMapRegionService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

/**
 * @author liqi
 * create  2024/6/12 9:33 下午
 */
@RestController
@RequestMapping(value = "/datasource")
@RequiredArgsConstructor
public class DataSourceController {

    private final IecsMapRegionService iecsMapRegionService;


    @GetMapping("/selectTest")
    public IecsMapRegion sendMessageToKafkaTopic(@RequestParam("id") Integer id) {
        IecsMapRegion iecsMapRegion = iecsMapRegionService.selectByPrimaryKey(id);
        return iecsMapRegion;
    }
}
