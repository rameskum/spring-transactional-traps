# spring-transactional-traps

[![build](https://github.com/rameskum/spring-transactional-traps/actions/workflows/build.yml/badge.svg)](https://github.com/rameskum/spring-transactional-traps/actions/workflows/build.yml)

Runnable tests for the post [@Transactional: The 5 Traps That Silently Lose Your Data](https://blogs.rameskum.com/posts/transactional-traps-spring-boot/). Each trap test passes because the surprising behaviour really happens, and each fix test shows the corrected version. It uses Spring Boot 4.1.2, JDK 25, JUnit 6 and an in-memory H2 database.

## Run

With JDK 25 installed:

```sh
./gradlew test
```

## Traps

All tests are in [TransactionalTrapsTest](src/test/java/com/example/traps/TransactionalTrapsTest.java).

| Trap | Test | Fix |
| --- | --- | --- |
| Self-invocation ignores `REQUIRES_NEW` | `trap1_selfInvocationIgnoresRequiresNew` | Move the method to a separate bean (`fix1_separateBeanRequiresNewSurvives`) |
| A checked exception commits | `trap2_checkedExceptionCommits` | `rollbackFor` (`fix2_rollbackForCheckedException`) |
| A caught inner failure still rolls back everything | `trap3_caughtInnerFailureStillExplodes` | `REQUIRES_NEW` in a separate bean (`fix3_requiresNewIsolatesInnerFailure`) |
| `readOnly` drops an update | `trap4_readOnlyDropsUpdateWithoutFlush` | No test: do not use `readOnly` as a write guard |
| `readOnly` drops an update even with `flush()` | `trap4b_evenExplicitFlushCannotSaveIt` | Same |
| `readOnly` still lets an `IDENTITY` insert through | `trap4c_identityInsertFiresEvenInReadOnly` | Same |
| N+1 queries hidden inside the transaction | `trap5_lazyLoadingIsNPlusOne` | Fetch join (`fix5_fetchJoinIsOneQuery`) |
