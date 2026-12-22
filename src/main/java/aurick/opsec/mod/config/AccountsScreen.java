package aurick.opsec.mod.config;

import aurick.opsec.mod.Opsec;
import aurick.opsec.mod.accounts.Account;
import aurick.opsec.mod.accounts.AccountManager;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.concurrent.CompletableFuture;

/** Account list pulled out of the OpSec settings tabs. */
public class AccountsScreen extends Screen {
    private final Screen parent;
    private String busyUuid;
    private boolean loggingOut;
    private int ticks;

    public AccountsScreen(Screen parent) {
        super(Component.literal("Accounts"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        AccountManager manager = AccountManager.getInstance();
        String current = this.minecraft.getUser().getName();
        int x = this.width / 2 - 110;
        int y = 36;
        this.addRenderableWidget(new StringWidget(x, 14, 220, 12, this.title, this.font));
        this.addRenderableWidget(Button.builder(Component.literal("Signed in as " + current), button -> {})
                .bounds(x, y, 220, 20).build()).active = false;
        y += 28;
        for (Account account : manager.getAccounts()) {
            if (y > this.height - 92) break;
            boolean loggedIn = current.equals(account.getUsername());
            String name = account.getUsername() + (account.isCracked() ? " (offline)" : "");
            if (account.getUuid() != null && account.getUuid().equals(this.busyUuid)) name = name + " ...";
            else if (loggedIn && this.loggingOut) name = name + " ...";
            else if (!account.isValid()) name = name + " (invalid)";
            int row = y;
            this.addRenderableWidget(Button.builder(Component.literal(loggedIn ? name + "  (logout)" : name), button -> {
                if (this.busyUuid != null || this.loggingOut) return;
                if (loggedIn) {
                    this.loggingOut = true;
                    this.rebuild();
                    CompletableFuture.runAsync(manager::logout).whenComplete((ok, error) ->
                            this.minecraft.execute(this::rebuild));
                } else {
                    this.busyUuid = account.getUuid();
                    this.rebuild();
                    CompletableFuture.runAsync(() -> {
                        if (account.login()) manager.setActiveAccountUuid(account.getUuid());
                    }).whenComplete((ok, error) -> this.minecraft.execute(() -> {
                        this.busyUuid = null;
                        this.rebuild();
                    }));
                }
            }).bounds(x, row, 176, 20).build());
            this.addRenderableWidget(Button.builder(Component.literal("X"), button -> {
                if (this.busyUuid != null || this.loggingOut) return;
                if (loggedIn) {
                    this.loggingOut = true;
                    CompletableFuture.runAsync(manager::logout).whenComplete((ok, error) -> this.minecraft.execute(() -> {
                        this.loggingOut = false;
                        manager.remove(account);
                        this.rebuild();
                    }));
                } else {
                    manager.remove(account);
                    this.rebuild();
                }
            }).bounds(x + 180, row, 40, 20).build());
            y += 24;
        }
        int bottom = this.height - 56;
        this.addRenderableWidget(Button.builder(Component.literal("Microsoft"), button ->
                this.minecraft.setScreenAndShow(new MicrosoftLoginScreen(this))
        ).bounds(x, bottom, 106, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Session"), button ->
                this.minecraft.setScreenAndShow(new AddAccountScreen(this))
        ).bounds(x + 114, bottom, 106, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Offline"), button ->
                this.minecraft.setScreenAndShow(new AddCrackedAccountScreen(this))
        ).bounds(x, bottom + 24, 106, 20).build());
        this.addRenderableWidget(Button.builder(Component.literal("Done"), button -> this.onClose())
                .bounds(x + 114, bottom + 24, 106, 20).build());
    }

    private void rebuild() {
        this.loggingOut = false;
        this.clearWidgets();
        this.init();
    }

    @Override
    public void tick() {
        super.tick();
        if (this.busyUuid != null || this.loggingOut) {
            this.ticks++;
            if (this.ticks % 10 == 0) {
                this.clearWidgets();
                this.init();
            }
        } else {
            this.ticks = 0;
        }
    }

    @Override
    public void onClose() {
        this.minecraft.setScreenAndShow(this.parent);
    }
}
