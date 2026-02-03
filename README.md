# WatchAll Collector

외부 인프라 관제 시스템인 **WatchAll**로부터 성능 데이터를 수집하여
내부 Kafka로 전송하는 **전용 수집기 애플리케이션**입니다.
수집된 데이터는 Spark 기반의 `DatapreProcessor-numeric` 애플리케이션이 소비되어
인프라 대시보드에 표시됩니다.

---

## 🧩 프로젝트 개요

이 프로젝트는 **WatchAll OpenAPI**와 **내부 UI 장비 메타 API**를 결합해,
장비별 성능 지표를 표준화된 Kafka 메시지로 내보냅니다. 처음 보는 개발자는 아래 흐름만 이해해도
전체 구조를 빠르게 파악할 수 있습니다.

- **입력**: WatchAll OpenAPI(토큰 발급/성능 조회), 내부 UI API(장비 메타)
- **처리**: 고정 메트릭 목록에 대해 `rscInfoList` 구성 → 최근 `window-minutes` 구간의 **마지막 non-null** 값만 사용
- **출력**: Kafka 토픽 `numeric` (Spark `DatapreProcessor-numeric`가 소비)
- **실행 방식**: Spring Scheduler `fixed-delay` (기본 5분)
- **테스트 모드**: `watchall.api.test-mode=true`면 외부 HTTP 호출 대신 예시 데이터로 동작

설정은 `src/main/resources/application.properties`, 메트릭 매핑은
`src/main/resources/config/metric-mapping.json`에서 관리합니다.

---

## 📌 주요 기능

1. **WatchAll OpenAPI 기반 성능 조회**

   - 토큰 발급 (`/api/token/get-token`)
   - 성능 조회 (`/api/performance/get-device-operation`)

2. **장비 메타 매핑**

   - 내부 UI API로 자원 목록 조회 (`internal.ui.device-list-url`)
   - `resourceId` ↔ `{ uuid, hostName }` 매핑

3. **메트릭 매핑 관리**

   - **metric-mapping.json** 기반
     고정 메트릭 목록만 조회

     - CPU 사용률 (`TOTAL_USERATE`)
     - DISK 사용률 (`DISK_USERATE`)
     - Memory 사용율 (`USERATE`)
     - Network 송신/수신 (`NET_BYTES_SENT_SEC`, `NET_BYTES_RECV_SEC`)
     - Apache 지표 (`APACHE_AVG_RESP_TIME`, `APACHE_TOTAL_ACCESSES_SEC`)
     - MySQL 지표 (`MYSQL_SLOW_QUERIES_DELTA`, `MYSQL_CONNECTIONS_DELTA`, `MYSQL_RESPONSE_TIME`)

   - 각 `rscId` → `metricName` 매핑

4. **데이터 정제 및 변환**

   - 최근 5분(`window-minutes`) 구간의 최신 non-null 포인트만 사용
   - `metricName` 접두부만 `name` 필드로 전송
   - `fields` 맵: `metricName` 마지막 세그먼트 → 값
   - `tags`: `{ host: hostName, device_id: resourceId }` 만 포함

5. **Kafka 전송**

   - 토픽 `numeric`
   - 기본 수집 주기: 5분 (`fixed-delay`)

---

## 🧭 전체 아키텍처 흐름

```plaintext
[스케줄러: 5분마다]
        ↓
1) 토큰 발급
   GET {watchall.api.base-url}/api/token/get-token?accessKey={}&secretKey={}
   → { "token": "…" }

        ↓
2) 장비 메타 조회
   GET {internal.ui.device-list-url}
   → [
       { resourceId:1, uuid:"dev-0001", hostName:"example-host-01" },
       …
     ]
   → Map<resourceId, MappingDeviceInfo>

        ↓
3) 메트릭 매핑 로드
   src/main/resources/config/metric-mapping.json
   → [
       { rscId:"TOTAL_USERATE",  metricName:"cpu.usage_perc" },
       { rscId:"DISK_USERATE",   metricName:"disk.used_percent" },
       { rscId:"USERATE",        metricName:"mem.used_percent" },
       { rscId:"NET_BYTES_SENT_SEC", metricName:"net.bytes_sent_sec" },
       { rscId:"APACHE_AVG_RESP_TIME", metricName:"apache.avg_resp_time" },
       …
     ]

        ↓
4) 성능 조회 API 호출
   POST {watchall.api.base-url}/api/performance/get-device-operation
   Body:
   {
     "rscInfoList":[
       {objId:1,rscId:"TOTAL_USERATE",rsctypeId:"TOTAL",managetypeId:"SMS",rscKey:"_"},
       …
     ],
     "isRaw":false,
     "statType":"AVG",
     "statTypeList":["AVG","MIN","MAX"],
     "startDatetime":"2025-07-08 10:00:00",
     "endDatetime":"2025-07-08 10:05:00"
   }
   → PerformanceResponse

        ↓
5) 데이터 정제 & 매핑
   • 최신 non-null 포인트 추출
   • name = metricName.split(".")[0]
   • fields = { metricName.split(".")[1] : value }
   • tags = { host: hostName, device_id: resourceId }

        ↓
6) Kafka 전송
   Topic: numeric
   {
     "name":   "disk",
     "fields": { "used_percent": 35.66 },
     "tags":   { "host":"example-host-01","device_id":"1" },
     "timestamp": 1751873125000
   }

        ↓
7) downstream:
   Kafka → Spark(DatapreProcessor-numeric) → UI
```

---

## ⚙️ 환경 설정 (`application.properties`)

```properties
# ▶ 스케줄링
collector.schedule.fixed-delay=300000        # 5분(밀리초)
watchall.api.performance.window-minutes=5    # 조회 윈도우 5분

# ▶ WatchAll OpenAPI
watchall.api.base-url=https://watchall.example.com
watchall.api.access-key=EXAMPLE_ACCESS_KEY
watchall.api.secret-key=EXAMPLE_SECRET_KEY

# ▶ 내부 UI API (장비 메타)
internal.ui.device-list-url=https://internal-ui.example.com:8080/inventory/resources/logical-groups/resources

# ▶ Kafka 설정
kafka.bootstrap.servers=kafka-broker.example.com:9092
kafka.topic.name=numeric

# ▶ 로깅
logging.level.com.expressway.app.watchallcollector=INFO

# ▶ 테스트 모드 (외부 HTTP 호출 대신 예시 데이터 사용)
watchall.api.test-mode=true
```

---

## 🗂️ metric-mapping.json 예시

**위치:** `src/main/resources/config/metric-mapping.json`

```json
[
  {
    "rscId": "TOTAL_USERATE",
    "metricName": "cpu.usage_perc"
  },
  {
    "rscId": "DISK_USERATE",
    "metricName": "disk.used_percent"
  },
  {
    "rscId": "USERATE",
    "metricName": "mem.used_percent"
  },
  {
    "rscId": "NET_BYTES_SENT_SEC",
    "metricName": "net.bytes_sent_sec"
  },
  {
    "rscId": "NET_BYTES_RECV_SEC",
    "metricName": "net.bytes_recv_sec"
  },
  {
    "rscId": "APACHE_AVG_RESP_TIME",
    "metricName": "apache.avg_resp_time"
  },
  {
    "rscId": "APACHE_TOTAL_ACCESSES_SEC",
    "metricName": "apache.TotalAccesses_sec"
  },
  {
    "rscId": "MYSQL_SLOW_QUERIES_DELTA",
    "metricName": "mysql.slow_queries_delta"
  },
  {
    "rscId": "MYSQL_CONNECTIONS_DELTA",
    "metricName": "mysql.connections_delta"
  },
  {
    "rscId": "MYSQL_RESPONSE_TIME",
    "metricName": "mysql.response_time"
  }
]
```

- `rscId`: WatchAll API 요청에 사용되는 메트릭 식별자
- `metricName`: Kafka 메시지 변환 시 사용되는 이름

---

## 📁 프로젝트 디렉토리 구조

```plaintext
src/main/java/com/expressway/app/watchallcollector
├── WatchallCollectorApplication.java
├── api/
│   └── WatchallApiClient.java
├── config/
│   ├── KafkaConfig.java
│   ├── MetricConfig.java
│   └── RestTemplateConfig.java
├── dto/
│   ├── TokenResponse.java
│   ├── PerformanceResponse.java
│   ├── MappingDeviceInfo.java
│   └── MetricMapping.java
├── kafka/
│   └── MetricKafkaProducer.java
├── scheduler/
│   └── WatchallScheduler.java
├── service/
│   ├── ResourceMetadataService.java
│   └── WatchallCollectorService.java
└── resources/
    ├── application.properties
    └── config/metric-mapping.json
```

---

## 🧾 Kafka 메시지 포맷

```json
{
  "name": "disk",
  "fields": { "used_percent": 35.66 },
  "tags": { "host": "example-host-01", "device_id": "1" },
  "timestamp": 1751873125000
}
```

---

## 🔐 주요 API 경로

| 기능           | HTTP 메소드 | 경로                                                        |
| -------------- | ----------- | ----------------------------------------------------------- |
| 토큰 발급      | GET         | `/api/token/get-token?accessKey={}&secretKey={}`            |
| 성능 정보 조회 | POST        | `/api/performance/get-device-operation`                     |
| 장비 메타 조회 | GET         | `internal.ui.device-list-url` (application.properties 참조) |

---

# 최종 파이프라인에서 호출하는 주요 API들의 **요청(Request)/응답(Response)** JSON 포맷 정리

## 1) 토큰 발급 API

**Endpoint**

```
GET /api/token/get-token?accessKey={accessKey}&secretKey={secretKey}
```

### 요청 파라미터

| 이름      | 타입   | 설명               |
| --------- | ------ | ------------------ |
| accessKey | string | OpenAPI Access Key |
| secretKey | string | OpenAPI Secret Key |

### 예시 요청

```
GET https://watchall.example.com/api/token/get-token?accessKey=EXAMPLE_ACCESS_KEY&secretKey=EXAMPLE_SECRET_KEY
```

### 응답 JSON 스키마

```jsonc
{
  "token": "string" // 신규 발급된 토큰 (유효기간 1일)
}
```

### 예시 응답

```json
{
  "token": "EXAMPLE_TOKEN"
}
```

---

## 2) 장비 메타 조회 API

**Endpoint**

```
GET {internal.ui.device-list-url}
```

### 요청 헤더/쿼리

- 별도 파라미터 없음

### 응답 JSON 스키마

```jsonc
[
  {
    "resourceId": 1, // WatchAll objId
    "uuid": "string", // 내부 시스템 device_id
    "hostName": "string" // 실제 호스트명 (Kafka 태그에 사용)
  }
  // …
]
```

### 예시 응답

```json
[
  { "resourceId": 1, "uuid": "dev-0001", "hostName": "example-host-01" },
  { "resourceId": 2, "uuid": "dev-0002", "hostName": "example-host-02" }
]
```

---

## 3) 성능 정보 조회 API

**Endpoint**

```
POST /api/performance/get-device-operation
```

### 요청 헤더

```http
Content-Type: application/json
OPENAPI-TOKEN: {token}
```

### 요청 바디(JSON 스키마)

```jsonc
{
  "rscInfoList": [
    {
      "objId": 1, // Integer: objId
      "rscId": "DISK_USERATE", // String: 조회할 메트릭 식별자
      "rsctypeId": "DISK", // String: 메트릭 타입 (rscId 앞부분)
      "managetypeId": "SMS", // String
      "rscKey": "_" // String
    }
    // …복수개
  ],
  "isRaw": false, // Boolean
  "statType": "AVG", // String
  "statTypeList": ["AVG", "MIN", "MAX"], // [String]
  "startDatetime": "2025-07-08 10:00:00", // String(‘yyyy-MM-dd HH:mm:ss’)
  "endDatetime": "2025-07-08 10:05:00" // String
}
```

### 예시 요청

```json
{
  "rscInfoList": [
    {
      "objId": 1,
      "rscId": "DISK_USERATE",
      "rsctypeId": "DISK",
      "managetypeId": "SMS",
      "rscKey": "_"
    }
  ],
  "isRaw": false,
  "statType": "AVG",
  "statTypeList": ["AVG", "MIN", "MAX"],
  "startDatetime": "2025-07-08 10:00:00",
  "endDatetime": "2025-07-08 10:05:00"
}
```

### 응답 JSON 스키마

```jsonc
{
  "performanceList": [
    {
      "name":      "string",   // 예: "_Total"
      "rscInfo": {
        "check_flag":          boolean,
        "hashkeyId":           number|null,
        "hashkeyIdString":     string,
        "objId":               number,
        "objName":             string,
        "managetypeId":        string,
        "managetypeName":      string,
        "rsctypeId":           string,
        "rsctypeName":         string,
        "rscId":               string,
        "rscName":             string,
        "rscKey":              string,
        "rscKeyName":          string,
        "rscUnit":             string,
        "customRsctypeFlag":   string,
        "hashString":          string,
        "key":                 string,
        "subKey":              string
      },
      "statType":  string,           // "AVG"
      "hashkeyId": number|null,
      "data": [
        [ number, number|null ],     // [ timestamp(ms), 값 ]
        // …
      ]
    }
    // …
  ]
}
```

### 예시 응답

```json
{
  "performanceList": [
    {
      "name": "_Total",
      "rscInfo": {
        "check_flag": false,
        "hashkeyId": null,
        "hashkeyIdString": "",
        "objId": 1,
        "objName": "example-host-01",
        "managetypeId": "SMS",
        "managetypeName": "서버",
        "rsctypeId": "DISK",
        "rsctypeName": "디스크",
        "rscId": "DISK_USERATE",
        "rscName": "디스크 사용률",
        "rscKey": "_",
        "rscKeyName": "_Total",
        "rscUnit": "%",
        "customRsctypeFlag": "N",
        "hashString": "1.SMS.DISK.DISK_USERATE._",
        "key": "",
        "subKey": ""
      },
      "statType": "AVG",
      "hashkeyId": null,
      "data": [
        [1699310400000, null],
        [1699310700000, 42.5]
      ]
    }
  ]
}
```

---

## 4) Kafka 메시지 포맷

- **전송 시점에 조합되는 최종 JSON**

```jsonc
{
  "name": "disk",
  "fields": {
    "used_percent": 42.5 // last data point 값
  },
  "tags": {
    "host": "example-host-01", // MappingDeviceInfo.hostName
    "device_id": "1" // MappingDeviceInfo.resourceId
  },
  "timestamp": 1699310700000 // last data point timestamp
}
```

---
