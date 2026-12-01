package com.nav.calculate.entity.PO;

import java.math.BigDecimal;

/**
 * @author  liqi
 * create  2024/6/12 9:37 下午
 */

/**
 * 区域表
 */
public class IecsMapRegion {
    /**
     * SEQ(resion_seq)
     */
    private Integer resionId;

    /**
     * 区域编号
     */
    private String regionCode;

    /**
     * 区域名称
     */
    private String regionName;

    /**
     * 几何图形区域
     */
    private String wkt;

    /**
     * 区域类型（1-路口，2-箱区,3-泊位转弯控制区域等,4-QC报道区,5-qc_uwb控制区域6.引桥区域7.锁钮缓冲区）
     */
    private BigDecimal regionType;

    /**
     * 前距离/半径
     */
    private BigDecimal distanceFir;

    /**
     * 后距离
     */
    private BigDecimal distanceSec;

    /**
     * 中心点
     */
    private String centralPoint;

    /**
     * 几何图形类型（1：矩形 2：圆形）
     */
    private BigDecimal figureType;

    /**
     * 路口区域类型 （A/B）
     */
    private String crossroadsType;

    /**
     * 路口区域编号
     */
    private String crossroadsCode;

    /**
     * 航次ID
     */
    private String shipNo;

    /**
     * 1船头2船尾
     */
    private String vesselPlace;

    /**
     * 箱区号(逗号分隔)
     */
    private String boxNo;

    /**
     * 第二个航次id的标志,1船头2船尾
     */
    private String vesselPlace2;

    /**
     * 合并区域的第二个航次id
     */
    private String shipNo2;

    public Integer getResionId() {
        return resionId;
    }

    public void setResionId(Integer resionId) {
        this.resionId = resionId;
    }

    public String getRegionCode() {
        return regionCode;
    }

    public void setRegionCode(String regionCode) {
        this.regionCode = regionCode;
    }

    public String getRegionName() {
        return regionName;
    }

    public void setRegionName(String regionName) {
        this.regionName = regionName;
    }

    public String getWkt() {
        return wkt;
    }

    public void setWkt(String wkt) {
        this.wkt = wkt;
    }

    public BigDecimal getRegionType() {
        return regionType;
    }

    public void setRegionType(BigDecimal regionType) {
        this.regionType = regionType;
    }

    public BigDecimal getDistanceFir() {
        return distanceFir;
    }

    public void setDistanceFir(BigDecimal distanceFir) {
        this.distanceFir = distanceFir;
    }

    public BigDecimal getDistanceSec() {
        return distanceSec;
    }

    public void setDistanceSec(BigDecimal distanceSec) {
        this.distanceSec = distanceSec;
    }

    public String getCentralPoint() {
        return centralPoint;
    }

    public void setCentralPoint(String centralPoint) {
        this.centralPoint = centralPoint;
    }

    public BigDecimal getFigureType() {
        return figureType;
    }

    public void setFigureType(BigDecimal figureType) {
        this.figureType = figureType;
    }

    public String getCrossroadsType() {
        return crossroadsType;
    }

    public void setCrossroadsType(String crossroadsType) {
        this.crossroadsType = crossroadsType;
    }

    public String getCrossroadsCode() {
        return crossroadsCode;
    }

    public void setCrossroadsCode(String crossroadsCode) {
        this.crossroadsCode = crossroadsCode;
    }

    public String getShipNo() {
        return shipNo;
    }

    public void setShipNo(String shipNo) {
        this.shipNo = shipNo;
    }

    public String getVesselPlace() {
        return vesselPlace;
    }

    public void setVesselPlace(String vesselPlace) {
        this.vesselPlace = vesselPlace;
    }

    public String getBoxNo() {
        return boxNo;
    }

    public void setBoxNo(String boxNo) {
        this.boxNo = boxNo;
    }

    public String getVesselPlace2() {
        return vesselPlace2;
    }

    public void setVesselPlace2(String vesselPlace2) {
        this.vesselPlace2 = vesselPlace2;
    }

    public String getShipNo2() {
        return shipNo2;
    }

    public void setShipNo2(String shipNo2) {
        this.shipNo2 = shipNo2;
    }
}