package ca.spliteven.digt2107spliteven.service;

import ca.spliteven.digt2107spliteven.model.GroupModel;
import ca.spliteven.digt2107spliteven.model.MemberModel;
import ca.spliteven.digt2107spliteven.model.PaymentMethod;
import ca.spliteven.digt2107spliteven.storage.AppData;
import ca.spliteven.digt2107spliteven.storage.Storage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

public class GroupServiceTest {
    private GroupService groupService;
    private GroupModel group;

    @BeforeEach
    void setUp() {
        group = new GroupModel("Apartment 4B");
        groupService = new GroupService();
    }

    @Test
    @DisplayName("TC-001 Create a group")
    void tc001_createGroup() {
        groupService.addGroup(group);

        List<GroupModel> groups = groupService.getGroups();

        assertEquals(1, groups.size());
        assertEquals(group, groups.get(0));
        assertNotNull(group.getId());
        assertEquals(0, group.getMembers().size());
    }

    @Test
    @DisplayName("TC-003 Add a member")
    void tc003_addMember() {
        groupService.addGroup(group);
        groupService.addMember(group, new MemberModel("Claire"));

        List<MemberModel> members = groupService.getGroups().get(0).getMembers();

        assertEquals(1, members.size());
        assertEquals("Claire", members.get(0).getName());
        assertNotNull(members.get(0).getId());
    }

    @Test
    @DisplayName("TC-004 Two members with the same name")
    void tc004_twoMembersWithTheSameName() {
        groupService.addGroup(group);
        groupService.addMember(group, new MemberModel("Claire"));
        groupService.addMember(group, new MemberModel("Claire"));

        List<MemberModel> members = groupService.getGroups().get(0).getMembers();

        assertEquals(2, members.size());
        assertEquals("Claire", members.get(0).getName());
        assertEquals("Claire", members.get(1).getName());
        assertNotEquals(members.get(0).getId(), members.get(1).getId());
    }

    @Test
    @DisplayName("TC-064 Rename a group")
    void tc064_renameGroup() {
        groupService.addGroup(group);
        groupService.addMember(group, new MemberModel("Claire"));
        groupService.addMember(group, new MemberModel("Adam"));
        groupService.addMember(group, new MemberModel("Francis"));
        final UUID originalId = group.getId();
        final List<MemberModel> originalMembers = List.copyOf(group.getMembers());

        groupService.saveGroupChanges(group, "Unit 12", List.of(), List.of());

        assertEquals(1, groupService.getGroups().size());
        final GroupModel renamed = groupService.getGroups().get(0);
        assertEquals("Unit 12", renamed.getName());
        assertEquals(originalId, renamed.getId());
        assertEquals(originalMembers, renamed.getMembers());
    }

    @Test
    @DisplayName("TC-065 Blank new group name is refused")
    void tc065_blankNewGroupNameIsRefused() {
        groupService.addGroup(group);

        for (String name : new String[] {"", "   "}) {
            IllegalArgumentException exception = assertThrows(IllegalArgumentException.class,
                    () -> groupService.saveGroupChanges(group, name,
                            List.of(new MemberModel("Edward")), List.of()));

            assertEquals("Group name cannot be blank", exception.getMessage());
            assertEquals("Apartment 4B", group.getName());
            assertEquals(0, group.getMembers().size(), "new members are not saved with a blank name");
        }
    }

    @Test
    @DisplayName("TC-075 Saving adds the new members to an existing group")
    void tc075_savingAddsNewMembers() throws IOException {
        final FailingStorage storage = new FailingStorage();
        final GroupService service = new GroupService(storage);
        service.addGroup(group);
        service.addMember(group, new MemberModel("Claire"));
        final MemberModel edward = new MemberModel("Edward");

        // A save that fails adds no one and keeps the old name.
        storage.failNextSave = true;
        assertThrows(UncheckedIOException.class,
                () -> service.saveGroupChanges(group, "Unit 12", List.of(edward), List.of()));
        assertEquals("Apartment 4B", group.getName());
        assertEquals(1, group.getMembers().size());

        storage.failNextSave = false;
        service.saveGroupChanges(group, "Apartment 4B", List.of(edward), List.of());

        final List<MemberModel> members = service.getGroups().get(0).getMembers();
        assertEquals(2, members.size());
        assertEquals("Claire", members.get(0).getName());
        assertSame(edward, members.get(1));
    }

    @Test
    @DisplayName("TC-037 Remove a member with a zero balance")
    void tc037_removeMemberWithZeroBalance() throws IOException {
        final FailingStorage storage = new FailingStorage();
        final GroupService service = new GroupService(storage);
        service.addGroup(group);
        final MemberModel claire = addMember(service, "Claire");
        final MemberModel adam = addMember(service, "Adam");
        final MemberModel francis = addMember(service, "Francis");
        final MemberModel edward = addMember(service, "Edward");

        // A save that fails removes no one.
        storage.failNextSave = true;
        assertThrows(UncheckedIOException.class, () -> service.saveGroupChanges(
                group, "Apartment 4B", List.of(), List.of(edward)));
        assertEquals(List.of(claire, adam, francis, edward), group.getActiveMembers());

        storage.failNextSave = false;
        service.saveGroupChanges(group, "Apartment 4B", List.of(), List.of(edward));

        assertEquals(List.of(claire, adam, francis), group.getActiveMembers());
        assertFalse(new ExpenseService(service).add(group, new ExpenseInput("10.00", claire,
                PaymentMethod.DEBIT, LocalDate.of(2026, 12, 1), "Groceries", "",
                List.of(claire, edward))).isValid(), "a removed member cannot share a new expense");
    }

    @Test
    @DisplayName("TC-038 A member with a balance cannot be removed")
    void tc038_memberWithBalanceCannotBeRemoved() {
        groupService.addGroup(group);
        final MemberModel claire = addMember(groupService, "Claire");
        final MemberModel adam = addMember(groupService, "Adam");
        final MemberModel francis = addMember(groupService, "Francis");
        final ExpenseService expenseService = new ExpenseService(groupService);
        assertTrue(expenseService.add(group, new ExpenseInput("30.00", claire,
                PaymentMethod.DEBIT, LocalDate.of(2026, 12, 1), "Groceries", "",
                List.of(claire, adam, francis))).isValid());

        final IllegalArgumentException owes = assertThrows(IllegalArgumentException.class,
                () -> groupService.saveGroupChanges(group, "Unit 12", List.of(), List.of(adam)));
        final IllegalArgumentException owed = assertThrows(IllegalArgumentException.class,
                () -> groupService.saveGroupChanges(group, "Unit 12", List.of(), List.of(claire)));

        assertEquals("Adam still owes $10.00", owes.getMessage());
        assertEquals("Claire is still owed $20.00", owed.getMessage());
        assertEquals("Apartment 4B", group.getName(), "nothing else is saved either");
        assertEquals(List.of(claire, adam, francis), group.getActiveMembers());
        assertEquals(Map.of(claire, 2000L, adam, -1000L, francis, -1000L),
                new BalanceService(expenseService).balancesFor(group));
    }

    private MemberModel addMember(GroupService service, String name) {
        final MemberModel member = new MemberModel(name);
        service.addMember(group, member);
        return member;
    }

    /** Loads nothing and refuses to save when told to, so rollback can be checked. */
    private static class FailingStorage implements Storage {
        boolean failNextSave;

        @Override
        public AppData load() {
            return AppData.empty();
        }

        @Override
        public void save(AppData appData) throws IOException {
            if (failNextSave) {
                throw new IOException("disk full");
            }
        }
    }
}
