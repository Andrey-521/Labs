# Лабораторная работа № 11. Консольный чат: сокеты, SLF4J и Logback
### ФИО: Луцык Андрей Сергеевич
### Группа: ФИТ-251

## Сборка
### mvn clean package

## Запуск
### Перед запуском для русском текста ведите
### chcp 65001

### Запуск сервера
### mvn "-Dfile.encoding=UTF-8" exec:java "-Dexec.mainClass=org.example.ChatServer"

### Запуск клиента
### mvn "-Dfile.encoding=UTF-8" exec:java "-Dexec.mainClass=org.example.ChatClient"