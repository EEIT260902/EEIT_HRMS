# EEIT_HRMS 人力資源管理系統

專題開發採用 **Spring Boot 4.2 + Thymeleaf + RESTful API + AJAX** 架構設計。

## 開發技術
- **Java**: 17
- **Framework**: Spring Boot 4.2.1 (Spring Web MVC / RESTful API, Spring Data JPA, Bean Validation)
- **View & Frontend**: Thymeleaf + JavaScript (`fetch` / AJAX) + CSS
- **Database**: Microsoft SQL Server
- **Build Tool**: Maven

## 專案目錄結構

```text
EEIT_HRMS/
├── database/                              
├── src/
│   ├── main/
│   │   ├── java/com/eeit/hrms/
│   │   │   ├── EeitHrmsApplication.java   
│   │   │   ├── common/                    
│   │   │   │   ├── config/
│   │   │   │   ├── controller/
│   │   │   │   ├── dto/
│   │   │   │   ├── exception/
│   │   │   │   └── util/
│   │   │   ├── security/                  
│   │   │   ├── employee/                
│   │   │   ├── attendance/                
│   │   │   ├── payroll/                   
│   │   │   ├── recruitment/             
│   │   │   └── performance/              
│   │   │       ├── controller/           
│   │   │       ├── dto/                 
│   │   │       ├── entity/               
│   │   │       ├── repository/            
│   │   │       └── service/               
│   │   └── resources/
│   │       ├── static/                   
│   │       │   ├── css/                 
│   │       │   ├── js/                    
│   │       │   │   └── api/               
│   │       │   └── images/               
│   │       ├── templates/            
│   │       │   ├── fragments/          
│   │       │   ├── employee/
│   │       │   ├── attendance/
│   │       │   ├── payroll/
│   │       │   ├── recruitment/
│   │       │   └── performance/
│   │       ├── application.properties
│   │       ├── application-dev.properties
│   │       └── application-local.properties.example
│   └── test/
│       └── java/com/eeit/hrms/
│           └── EeitHrmsApplicationTests.java
└── pom.xml
```


### 本機 SQL Server
databasename:HRMSDB
username:EEIT02
