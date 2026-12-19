package com.example.bank;

import com.example.bank.dao.FileTransactionDao;
import com.example.bank.dao.TransactionDao;
import com.example.bank.exception.AccountNotFoundException;
import com.example.bank.exception.InsufficientFundsException;
import com.example.bank.iterator.TransactionIterator;
import com.example.bank.model.Transaction;
import com.example.bank.repository.AccountRepository;
import com.example.bank.repository.InMemoryAccountRepository;
import com.example.bank.service.BankService;
import java.math.BigDecimal;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Точка входа в консольную банковскую систему.
 */
public class Main {
    public static void main(String[] args) {
        AccountRepository repository = new InMemoryAccountRepository();
        TransactionDao dao = new FileTransactionDao(Paths.get("bank-data"));
        BankService bankService = new BankService(repository, dao);

        bankService.recover();
        if (repository.findAll().isEmpty()) {
            for (int i = 1; i <= 10; i++) {
                bankService.createAccount("ACC-" + i, "User-" + i, new BigDecimal("1000.00"));
            }
        }

        System.out.println("Общий баланс при старте: " + bankService.getTotalBalance());
        printMenu();

        try (Scanner scanner = new Scanner(System.in)) {
            while (scanner.hasNextLine()) {
                String cmd = scanner.nextLine().trim();
                try {
                    switch (cmd) {
                        case "1":
                            System.out.print("ID, владелец, баланс: ");
                            String[] c = scanner.nextLine().trim().split("\\s+");
                            bankService.createAccount(c[0], c[1], new BigDecimal(c[2]));
                            System.out.println("Счёт создан.");
                            break;
                        case "2":
                            System.out.print("ID, сумма: ");
                            String[] d = scanner.nextLine().trim().split("\\s+");
                            bankService.deposit(d[0], new BigDecimal(d[1]));
                            System.out.println("Пополнено.");
                            break;
                        case "3":
                            System.out.print("ID, сумма: ");
                            String[] w = scanner.nextLine().trim().split("\\s+");
                            bankService.withdraw(w[0], new BigDecimal(w[1]));
                            System.out.println("Снято.");
                            break;
                        case "4":
                            System.out.print("Откуда, куда, сумма: ");
                            String[] t = scanner.nextLine().trim().split("\\s+");
                            boolean ok = bankService.transfer(t[0], t[1], new BigDecimal(t[2]));
                            System.out.println(ok ? "Перевод выполнен." : "На балансе недостаточно средств.");
                            break;
                        case "5":
                            runStressTransfers(bankService, 10_000, 8);
                            break;
                        case "6":
                            TransactionIterator it = bankService.transactionIterator();
                            while (it.hasNext()) {
                                Transaction tx = it.next();
                                System.out.println(tx);
                            }
                            break;
                        case "7":
                            bankService.saveSnapshot();
                            System.out.println("Снапшот сохранён. Общий баланс: " + bankService.getTotalBalance());
                            break;
                        case "0":
                            bankService.saveSnapshot();
                            System.out.println("Выход.");
                            return;
                        default:
                            printMenu();
                    }
                } catch (InsufficientFundsException e) {
                    System.out.println("Ошибка: на балансе недостаточно средств.");
                } catch (AccountNotFoundException e) {
                    System.out.println("Ошибка: " + e.getMessage());
                } catch (NumberFormatException e) {
                    System.out.println("Ошибка: некорректный формат суммы (используйте число, например 100.50).");
                } catch (ArrayIndexOutOfBoundsException e) {
                    System.out.println("Ошибка: недостаточно аргументов. Проверьте формат ввода.");
                } catch (IllegalArgumentException e) {
                    System.out.println("Ошибка: " + e.getMessage());
                } catch (Exception e) {
                    System.out.println("Непредвиденная ошибка: " + e.getMessage());
                }
            }
        }
    }

    private static void runStressTransfers(BankService service, int count, int threads) {
        BigDecimal before = service.getTotalBalance();
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        List<Callable<Boolean>> tasks = new ArrayList<>(count);

        for (int i = 0; i < count; i++) {
            final int idx = i;
            tasks.add(() -> {
                String from = "ACC-" + ((idx % 10) + 1);
                String to = "ACC-" + (((idx + 3) % 10) + 1);
                return service.transfer(from, to, new BigDecimal("1.00"));
            });
        }

        int success = 0;
        try {
            List<Future<Boolean>> futures = pool.invokeAll(tasks);
            for (Future<Boolean> f : futures) {
                if (f.get()) {
                    success++;
                }
            }
        } catch (Exception e) {
            throw new IllegalStateException("Stress test failed", e);
        } finally {
            pool.shutdown();
        }

        BigDecimal after = service.getTotalBalance();
        System.out.printf("Переводов: %d (успешно: %d). Баланс до: %s, после: %s%n",
                count, success, before, after);
    }

    private static void printMenu() {
        System.out.println("1 - Создать счёт | 2 - Пополнить | 3 - Снять | 4 - Перевод | "
                + "5 - Стресс-тест (10 000 переводов) | 6 - Журнал | 7 - Снапшот | 0 - Выход");
    }
}