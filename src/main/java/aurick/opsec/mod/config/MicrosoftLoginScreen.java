package aurick.opsec.mod.config;

import aurick.opsec.mod.Opsec;
import aurick.opsec.mod.accounts.AccountManager;
import aurick.opsec.mod.accounts.MicrosoftAuth;
import aurick.opsec.mod.accounts.SessionAccount;
import java.net.URI;
import net.minecraft.util.Util;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.StringWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Shows a Microsoft device code and waits until the account can be used in-game. */
public class MicrosoftLoginScreen extends Screen {
    private final Screen parent;
    private MicrosoftAuth.Code code;
    private String status = "Starting Microsoft sign-in...";
    private StringWidget statusLabel;
    private boolean done;
    private volatile boolean polling;

    public MicrosoftLoginScreen(Screen parent) {
        super(Component.literal("Microsoft sign-in"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int x = this.width / 2 - 100;
        this.addRenderableWidget(new StringWidget(x, this.height / 2 - 58, 200, 12, this.title, this.font));
        if (this.code != null) {
            this.addRenderableWidget(new StringWidget(x, this.height / 2 - 30, 200, 12,
                    Component.literal(this.code.userCode()), this.font));
        }
        this.statusLabel = new StringWidget(x, this.height / 2 - 8, 200, 12, Component.literal(this.status), this.font);
        this.addRenderableWidget(this.statusLabel);
        this.addRenderableWidget(Button.builder(Component.literal("Open Microsoft"), button -> {
            if (this.code != null) Util.getPlatform().openUri(URI.create(this.code.verificationUri()));
        }).bounds(x, this.height / 2 + 16, 96, 20).build()).active = this.code != null;
        this.addRenderableWidget(Button.builder(Component.literal("Copy code"), button -> {
            if (this.code != null) this.minecraft.keyboardHandler.setClipboard(this.code.userCode());
        }).bounds(x + 104, this.height / 2 + 16, 96, 20).build()).active = this.code != null;
        this.addRenderableWidget(Button.builder(Component.literal("Cancel"), button -> this.onClose())
                .bounds(x, this.height / 2 + 42, 200, 20).build());
        if (this.code == null && !this.polling && !this.done) this.begin();
    }

    private void begin() {
        this.polling = true;
        Thread.startVirtualThread(() -> {
            try {
                MicrosoftAuth.Code started = MicrosoftAuth.start();
                this.minecraft.execute(() -> {
                    this.code = started;
                    this.status = "Enter this code in the browser";
                    this.rebuild();
                    Util.getPlatform().openUri(URI.create(started.verificationUri()));
                    this.minecraft.keyboardHandler.setClipboard(started.userCode());
                });
                long deadline = System.currentTimeMillis() + 15 * 60 * 1000L;
                while (System.currentTimeMillis() < deadline && !this.done) {
                    Thread.sleep(Math.max(3, started.intervalSeconds()) * 1000L);
                    MicrosoftAuth.Tokens tokens = MicrosoftAuth.poll(started.deviceCode());
                    if (tokens == null) continue;
                    this.minecraft.execute(this::showChecking);
                    SessionAccount account = SessionAccount.fromMicrosoftAccess(tokens.accessToken(), tokens.refreshToken());
                    this.minecraft.execute(() -> this.finish(account));
                    return;
                }
                this.minecraft.execute(() -> {
                    this.status = "Microsoft sign-in timed out";
                    this.polling = false;
                });
            } catch (Exception error) {
                Opsec.LOGGER.warn("[OpSec] Microsoft sign-in failed: {}", error.getMessage());
                this.minecraft.execute(() -> {
                    this.status = error.getMessage() == null ? "Microsoft sign-in failed" : error.getMessage();
                    this.polling = false;
                });
            }
        });
    }

    private void showChecking() {
        this.status = "Checking Minecraft ownership...";
        if (this.statusLabel != null) this.statusLabel.setMessage(Component.literal(this.status));
    }

    private void finish(SessionAccount account) {
        this.polling = false;
        this.done = true;
        if (account == null || !account.hasValidInfo()) {
            this.status = account == null || account.getLastError() == null
                    ? "Microsoft sign-in failed" : account.getLastError();
            return;
        }
        AccountManager manager = AccountManager.getInstance();
        manager.add(account);
        if (account.login()) manager.setActiveAccountUuid(account.getUuid());
        this.minecraft.setScreenAndShow(this.parent);
    }

    private void rebuild() {
        this.clearWidgets();
        this.init();
    }

    @Override
    public void onClose() {
        this.done = true;
        this.minecraft.setScreenAndShow(this.parent);
    }
}
