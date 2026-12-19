# Банковская система (Вариант 3)

Выполнил: Карымов Андрей 25кнт-6.

Консольное приложение на **Java 8+** для моделирования многопоточных операций над банковскими счетами.

## Возможности
- Создание счетов с неотрицательным начальным балансом.
- Пополнение, снятие и перевод средств между счетами.
- Стресс-тест из 10 000 параллельных переводов с проверкой сохранения общей суммы средств.
- Запрет отрицательного баланса (`BigDecimal` + проверки под блокировкой).
- Журнал транзакций (`bank-data/transactions.log`) и атомарные снапшоты (`bank-data/accounts.snapshot`).
- Восстановление после некорректного завершения при запуске (`BankService.recover()`).

## Паттерны и архитектура
- **Repository** — `AccountRepository` / `InMemoryAccountRepository`.
- **DAO** — `TransactionDao` / `FileTransactionDao`.
- **Iterator** — `TransactionIterator`.

## Сборка и запуск
```bash
javac -encoding UTF-8 -d out $(find src/main/java -name "*.java")
java -cp out com.example.bank.Main
```
```PowerShell
$sources = Get-ChildItem -Path src/main/java -Filter *.java -Recurse | ForEach-Object { $_.FullName }
New-Item -ItemType Directory -Force -Path out | Out-Null
javac -encoding UTF-8 -d out $sources
java -cp out com.example.bank.Main
```