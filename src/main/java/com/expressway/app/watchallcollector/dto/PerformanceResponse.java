package com.expressway.app.watchallcollector.dto;

import java.util.List;

/**
 * PerformanceResponse
 * /api/performance/get-device-operation 응답 DTO
 */
public class PerformanceResponse {
    private List<PerformanceItem> performanceList;

    public List<PerformanceItem> getPerformanceList() {
        return performanceList;
    }

    public void setPerformanceList(List<PerformanceItem> performanceList) {
        this.performanceList = performanceList;
    }

    public static class PerformanceItem {
        private String name;
        private RscInfo rscInfo;
        private String statType;
        private List<List<Object>> data;

        public String getName() {
            return name;
        }

        public void setName(String name) {
            this.name = name;
        }

        public RscInfo getRscInfo() {
            return rscInfo;
        }

        public void setRscInfo(RscInfo rscInfo) {
            this.rscInfo = rscInfo;
        }

        public String getStatType() {
            return statType;
        }

        public void setStatType(String statType) {
            this.statType = statType;
        }

        public List<List<Object>> getData() {
            return data;
        }

        public void setData(List<List<Object>> data) {
            this.data = data;
        }
    }

    public static class RscInfo {
        private boolean check_flag;
        private Long hashkeyId;
        private String hashkeyIdString;
        private int objId;
        private String objName;
        private String managetypeId;
        private String managetypeName;
        private String rsctypeId;
        private String rsctypeName;
        private String rscId;
        private String rscName;
        private String rscKey;
        private String rscKeyName;
        private String rscUnit;
        private String customRsctypeFlag;
        private String hashString;
        private String key;
        private String subKey;

        public boolean isCheck_flag() {
            return check_flag;
        }

        public void setCheck_flag(boolean check_flag) {
            this.check_flag = check_flag;
        }

        public Long getHashkeyId() {
            return hashkeyId;
        }

        public void setHashkeyId(Long hashkeyId) {
            this.hashkeyId = hashkeyId;
        }

        public String getHashkeyIdString() {
            return hashkeyIdString;
        }

        public void setHashkeyIdString(String hashkeyIdString) {
            this.hashkeyIdString = hashkeyIdString;
        }

        public int getObjId() {
            return objId;
        }

        public void setObjId(int objId) {
            this.objId = objId;
        }

        public String getObjName() {
            return objName;
        }

        public void setObjName(String objName) {
            this.objName = objName;
        }

        public String getManagetypeId() {
            return managetypeId;
        }

        public void setManagetypeId(String managetypeId) {
            this.managetypeId = managetypeId;
        }

        public String getManagetypeName() {
            return managetypeName;
        }

        public void setManagetypeName(String managetypeName) {
            this.managetypeName = managetypeName;
        }

        public String getRsctypeId() {
            return rsctypeId;
        }

        public void setRsctypeId(String rsctypeId) {
            this.rsctypeId = rsctypeId;
        }

        public String getRsctypeName() {
            return rsctypeName;
        }

        public void setRsctypeName(String rsctypeName) {
            this.rsctypeName = rsctypeName;
        }

        public String getRscId() {
            return rscId;
        }

        public void setRscId(String rscId) {
            this.rscId = rscId;
        }

        public String getRscName() {
            return rscName;
        }

        public void setRscName(String rscName) {
            this.rscName = rscName;
        }

        public String getRscKey() {
            return rscKey;
        }

        public void setRscKey(String rscKey) {
            this.rscKey = rscKey;
        }

        public String getRscKeyName() {
            return rscKeyName;
        }

        public void setRscKeyName(String rscKeyName) {
            this.rscKeyName = rscKeyName;
        }

        public String getRscUnit() {
            return rscUnit;
        }

        public void setRscUnit(String rscUnit) {
            this.rscUnit = rscUnit;
        }

        public String getCustomRsctypeFlag() {
            return customRsctypeFlag;
        }

        public void setCustomRsctypeFlag(String customRsctypeFlag) {
            this.customRsctypeFlag = customRsctypeFlag;
        }

        public String getHashString() {
            return hashString;
        }

        public void setHashString(String hashString) {
            this.hashString = hashString;
        }

        public String getKey() {
            return key;
        }

        public void setKey(String key) {
            this.key = key;
        }

        public String getSubKey() {
            return subKey;
        }

        public void setSubKey(String subKey) {
            this.subKey = subKey;
        }
    }
}
