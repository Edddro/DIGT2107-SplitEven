package ca.spliteven.digt2107spliteven.service;

import ca.spliteven.digt2107spliteven.model.Debt;
import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.model.MemberModel;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

public final class BalanceSummaryService {

    private static final DateTimeFormatter DATE =
            DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);

    private final BalanceService balanceService;

    public BalanceSummaryService(BalanceService balanceService) {
        this.balanceService = Objects.requireNonNull(balanceService);
    }

    public String textFor(GroupModel group, LocalDate date) {
        Objects.requireNonNull(group, "group");
        Objects.requireNonNull(date, "date");
        StringBuilder text = new StringBuilder();
        text.append(group.getName()).append('\n');
        text.append(date.format(DATE)).append('\n');
        text.append('\n');
        for (Map.Entry<MemberModel, Long> entry : balanceService.balancesFor(group).entrySet()) {
            text.append(balanceLine(entry.getKey(), entry.getValue())).append('\n');
        }
        text.append('\n');
        List<Debt> debts = balanceService.debtsFor(group);
        if (debts.isEmpty()) {
            text.append("Everyone is settled.\n");
        } else {
            for (Debt debt : debts) {
                text.append(debt.getDebtor().getName())
                        .append(" owes ")
                        .append(debt.getCreditor().getName())
                        .append(" $")
                        .append(Money.format(debt.getAmountCents()))
                        .append('\n');
            }
        }
        return text.toString();
    }

    public boolean save(GroupModel group, LocalDate date, Path file) throws IOException {
        if (file == null) {
            return false;
        }
        Files.write(file, textFor(group, date).getBytes(StandardCharsets.UTF_8));
        return true;
    }

    private static String balanceLine(MemberModel member, long cents) {
        if (cents > 0) {
            return member.getName() + " is owed $" + Money.format(cents);
        }
        if (cents < 0) {
            return member.getName() + " owes $" + Money.format(-cents);
        }
        return member.getName() + " is settled up";
    }
}
