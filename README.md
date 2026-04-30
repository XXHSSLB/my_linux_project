# Resume Generator

一个简单的 Java 简历生成网站。用户填写个人资料后，页面会即时渲染出一份结构化简历预览。

## 技术栈

- Java 17
- Spring Boot 3
- Thymeleaf
- Maven

## 功能

- 填写个人基本信息
- 输入技能、教育经历、工作经历、项目经历
- 自动把多行文本按条目拆分并展示成简历
- 单页表单 + 预览，打开即可使用

## 启动方式

```bash
mvn spring-boot:run
```

启动后访问：

```text
http://localhost:8080
```

## 测试

```bash
mvn test
```
