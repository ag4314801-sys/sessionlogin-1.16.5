package dev.elv1n200.sessionlogin.screen;

import dev.elv1n200.sessionlogin.SessionLogin;
import dev.elv1n200.sessionlogin.account.Account;
import dev.elv1n200.sessionlogin.util.ApiUtils;
import dev.elv1n200.sessionlogin.util.Notifier;
import dev.elv1n200.sessionlogin.util.SessionUtils;
import dev.elv1n200.sessionlogin.util.SkinCache;
import dev.elv1n200.sessionlogin.util.TokenUtils;
import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.util.Session;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.text.LiteralText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

import static dev.elv1n200.sessionlogin.util.FormattingUtils.surroundWithObfuscated;

public class AccountManagerScreen extends Screen {

	private static final int PER_PAGE = 5;

	/** token -> valid? cached across screen opens to avoid API spam. */
	private static final Map<String, Boolean> VALIDITY =
			new ConcurrentHashMap<>();

	/** tokens whose validation thread is currently running. */
	private static final Set<String> CHECKING =
			ConcurrentHashMap.newKeySet();

	private enum Sort {RECENT, NAME, EXPIRY}

	private static Sort sort = Sort.RECENT;
	private static String query = "";

	private Text status = new LiteralText("");
	private TextFieldWidget searchField;
	private int page = 0;

	private int titleY;
	private int statusY;
	private int emptyY;
	private int rowStart;
	private List<Account> visibleAccounts = Collections.emptyList();

	public AccountManagerScreen() {
		super(new LiteralText(""));
	}

	private void rebuildScreen() {
		if (this.client != null) {
			this.init(this.client, this.width, this.height);
		}
	}

	@Override
	protected void init() {
		int cx = this.width / 2;

		if (SessionLogin.accountStore.isLocked()) {
			int ly = (this.height - 45) / 2;
			this.titleY = ly - 30;
			this.statusY = -100;
			this.emptyY = -100;
			this.addButton(new ButtonWidget(cx - 100, ly, 200, 20,
					new LiteralText("Unlock Vault"), b -> {
						assert this.client != null;
						this.client.openScreen(new UnlockScreen());
					}));
			this.addButton(new ButtonWidget(cx - 100, ly + 25, 200, 20,
					new LiteralText("Back"), b -> {
						assert this.client != null;
						this.client.openScreen(new MultiplayerScreen(new TitleScreen()));
					}));
			return;
		}

		List<Account> all = filteredSorted();
		startValidation(all);

		int maxPage = Math.max(0, (all.size() - 1) / PER_PAGE);
		page = Math.min(page, maxPage);
		int start = page * PER_PAGE;
		int end = Math.min(all.size(), start + PER_PAGE);
		int visibleRows = Math.max(1, end - start);

		int contentH = 12 + 16 + 24 + visibleRows * 24 + 6 + 20 + (4 + 20) * 4;
		int top = Math.max(28, (this.height - contentH) / 2);

		this.titleY = top;
		this.statusY = top + 12;

		int searchY = top + 28;
		searchField = new TextFieldWidget(this.textRenderer,
				cx - 130, searchY + 1, 180, 18, new LiteralText("Search"));
		searchField.setMaxLength(48);
		searchField.setText(query);
		searchField.setChangedListener(s -> {
			if (!s.equals(query)) {
				query = s;
				page = 0;
				this.rebuildScreen();
			}
		});
		this.addChild(searchField);

		this.addButton(new ButtonWidget(cx + 55, searchY, 75, 20,
				new LiteralText("Sort: " + sort.name()), b -> {
					sort = Sort.values()[(sort.ordinal() + 1) % Sort.values().length];
					this.rebuildScreen();
				}));

		this.rowStart = top + 52;
		this.emptyY = this.rowStart + 6;
		this.visibleAccounts = all.subList(start, end);

		for (int i = start; i < end; i++) {
			final Account acc = all.get(i);
			int rowY = this.rowStart + (i - start) * 24;

			this.addButton(new ButtonWidget(cx - 130, rowY, 190, 20,
					rowLabel(acc), b -> switchTo(acc)));

			this.addButton(new ButtonWidget(cx + 62, rowY, 28, 20,
					new LiteralText("E"), b -> {
						assert this.client != null;
						this.client.openScreen(new EditEntryScreen(acc));
					}));

			this.addButton(new ButtonWidget(cx + 92, rowY, 38, 20,
					new LiteralText("X").formatted(Formatting.RED), b -> {
						SessionLogin.accountStore.remove(acc);
						this.rebuildScreen();
					}));
		}

		int navY = rowStart + visibleRows * 24 + 6;

		ButtonWidget prev = new ButtonWidget(cx - 130, navY, 60, 20,
				new LiteralText("< Prev"), b -> {
					page--;
					this.rebuildScreen();
				});
		prev.active = page > 0;
		this.addButton(prev);

		ButtonWidget next = new ButtonWidget(cx - 65, navY, 60, 20,
				new LiteralText("Next >"), b -> {
					page++;
					this.rebuildScreen();
				});
		next.active = page < maxPage;
		this.addButton(next);

		this.addButton(new ButtonWidget(cx + 5, navY, 125, 20,
				new LiteralText("Add by Token"), b -> {
					assert this.client != null;
					this.client.openScreen(new LoginScreen());
				}));

		this.addButton(new ButtonWidget(cx - 130, navY + 24, 85, 20,
				new LiteralText("Save Current"), b -> {
					try {
						Session s = SessionLogin.currentSession;
						Account a = new Account(s.getUsername(), s.getUsername(),
								SessionUtils.dashUuid(s.getUuid()),
								s.getAccessToken());
						a.touch();
						SessionLogin.accountStore.add(a);
						status = ok("Saved " + s.getUsername());
						this.rebuildScreen();
					} catch (Exception e) {
						status = bad("Could not save session");
					}
				}));

		this.addButton(new ButtonWidget(cx - 43, navY + 24, 85, 20,
				new LiteralText("Bulk Import"), b -> {
					assert this.client != null;
					this.client.openScreen(new BulkImportScreen());
				}));

		ButtonWidget restore = new ButtonWidget(cx + 44, navY + 24, 86, 20,
				new LiteralText("Use Original"), b -> {
					SessionUtils.restoreSession();
					status = ok("Restored original session");
				});
		restore.active = !SessionUtils.isOriginalActive();
		this.addButton(restore);

		this.addButton(new ButtonWidget(cx - 130, navY + 48, 85, 20,
				new LiteralText("Edit Account"), b -> {
					assert this.client != null;
					this.client.openScreen(new EditAccountScreen());
				}));

		String vaultLbl = SessionLogin.vault.isPasswordMode()
				? "Vault: PW" : "Vault: Local";
		this.addButton(new ButtonWidget(cx - 43, navY + 48, 85, 20,
				new LiteralText(vaultLbl), b -> {
					assert this.client != null;
					this.client.openScreen(new SetPasswordScreen());
				}));

		this.addButton(new ButtonWidget(cx + 44, navY + 48, 86, 20,
				new LiteralText("Settings"), b -> {
					assert this.client != null;
					this.client.openScreen(new SettingsScreen(this));
				}));

		this.addButton(new ButtonWidget(cx - 130, navY + 72, 85, 20,
				new LiteralText("Add Offline"), b -> {
					assert this.client != null;
					this.client.openScreen(new AddOfflineAccountScreen());
				}));

		this.addButton(new ButtonWidget(cx - 43, navY + 72, 85, 20,
				new LiteralText("Import"), b -> {
					assert this.client != null;
					this.client.openScreen(new ImportExportScreen(true));
				}));

		this.addButton(new ButtonWidget(cx + 44, navY + 72, 86, 20,
				new LiteralText("Export"), b -> {
					assert this.client != null;
					this.client.openScreen(new ImportExportScreen(false));
				}));

		this.addButton(new ButtonWidget(cx - 100, navY + 96, 200, 20,
				new LiteralText("Back"), b -> {
					assert this.client != null;
					this.client.openScreen(new MultiplayerScreen(new TitleScreen()));
				}));
	}

	private List<Account> filteredSorted() {
		List<Account> list = new ArrayList<>();
		String q = query.toLowerCase(Locale.ROOT).trim();
		for (Account a : SessionLogin.accountStore.accounts()) {
			if (q.isEmpty()
					|| a.label().toLowerCase(Locale.ROOT).contains(q)
					|| a.username().toLowerCase(Locale.ROOT).contains(q)
					|| a.notes().toLowerCase(Locale.ROOT).contains(q)) {
				list.add(a);
			}
		}
		switch (sort) {
			case NAME:
				list.sort(Comparator.comparing(
						a -> a.username().toLowerCase(Locale.ROOT)));
				break;
			case RECENT:
				list.sort(Comparator.comparingLong(
						Account::lastUsed).reversed());
				break;
			case EXPIRY:
				list.sort(Comparator.comparingLong(
						a -> TokenUtils.expiryEpochSeconds(a.token())));
				break;
			default:
				break;
		}
		return list;
	}

	private Text rowLabel(Account acc) {
		String pad = "    ";
		if (acc.isOffline()) {
			return new LiteralText(pad + acc.label() + "  ")
					.append(new LiteralText("[offline]").formatted(Formatting.DARK_GRAY));
		}
		String exp = acc.hasToken() ? TokenUtils.expiryLabel(acc.token())
				: "locked";
		Boolean valid = acc.hasToken() ? VALIDITY.get(acc.token()) : null;
		String mark = valid == null ? "?" : (valid ? "OK" : "X");
		Formatting c = valid == null ? Formatting.GRAY
				: (valid ? Formatting.GREEN : Formatting.RED);
		return new LiteralText(pad + acc.label() + "  ")
				.append(new LiteralText("[" + exp + "]")
						.formatted(TokenUtils.isExpired(acc.token())
								? Formatting.RED : Formatting.DARK_GRAY))
				.append(new LiteralText(" " + mark).formatted(c));
	}

	private void startValidation(List<Account> list) {
		for (Account a : list) {
			if (!a.hasToken() || a.isOffline()) {
				continue;
			}
			final String t = a.token();
			if (VALIDITY.containsKey(t) || !CHECKING.add(t)) {
				continue;
			}
			new Thread(() -> {
				try {
					VALIDITY.put(t, ApiUtils.tokenLooksValid(t));
				} finally {
					CHECKING.remove(t);
				}
			}, "AccValidate").start();
		}
	}

	private void switchTo(Account acc) {
		try {
			if (acc.isOffline()) {
				SessionUtils.setSession(SessionUtils.createSession(
						acc.username(), acc.uuid(), ""));
				acc.touch();
				SessionLogin.accountStore.save();
				status = ok("Switched to " + acc.username() + " (offline)");
				Notifier.loggedIn(acc.username());
				return;
			}
			if (!acc.hasToken()) {
				status = bad("Vault locked");
				return;
			}
			SessionUtils.setSession(SessionUtils.createSession(
					acc.username(), acc.uuid(), acc.token()));
			acc.touch();
			SessionLogin.accountStore.save();
			if (TokenUtils.isExpired(acc.token())) {
				status = surroundWithObfuscated(new LiteralText(
						"Switched (token expired!)")
						.formatted(Formatting.YELLOW), 3);
			} else {
				status = ok("Switched to " + acc.username());
			}
			Notifier.loggedIn(acc.username());
		} catch (Exception e) {
			status = bad("Failed to switch account");
		}
	}

	private void drawHeads(MatrixStack matrices) {
		if (visibleAccounts.isEmpty()) {
			return;
		}
		int cx = this.width / 2;
		int x = cx - 128;
		for (int i = 0; i < visibleAccounts.size(); i++) {
			Account a = visibleAccounts.get(i);
			int y = rowStart + i * 24 + 2;
			Identifier head = SkinCache.head(a.uuid());
			if (head != null && this.client != null) {
				this.client.getTextureManager().bindTexture(head);
				DrawableHelper.drawTexture(matrices, x, y, 0.0F, 0.0F, 16, 16, 16, 16);
			} else {
				DrawableHelper.fill(matrices, x, y, x + 16, y + 16, 0x66202020);
			}
		}
	}

	private static Text ok(String m) {
		return surroundWithObfuscated(
				new LiteralText(m).formatted(Formatting.GREEN), 4);
	}

	private static Text bad(String m) {
		return surroundWithObfuscated(
				new LiteralText(m).formatted(Formatting.RED), 4);
	}

	@Override
	public void render(MatrixStack matrices, int mouseX, int mouseY, float delta) {
		this.renderBackground(matrices);
		super.render(matrices, mouseX, mouseY, delta);
		drawHeads(matrices);
		drawCenteredText(matrices, this.textRenderer,
				surroundWithObfuscated(new LiteralText("Account Manager")
						.formatted(Formatting.AQUA), 4),
				this.width / 2, this.titleY, 0xFFFFFF);
		drawCenteredText(matrices, this.textRenderer, this.status,
				this.width / 2, this.statusY, 0xFFFFFF);
		if (!SessionLogin.accountStore.isLocked()) {
			searchField.render(matrices, mouseX, mouseY, delta);
			if (filteredSorted().isEmpty()) {
				drawCenteredText(matrices, this.textRenderer,
						new LiteralText(query.isEmpty()
								? "No saved accounts yet" : "No matches")
								.formatted(Formatting.GRAY),
						this.width / 2, this.emptyY, 0xFFFFFF);
			}
		}
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
		if (searchField != null && searchField.keyPressed(keyCode, scanCode, modifiers)) {
			return true;
		}
		return super.keyPressed(keyCode, scanCode, modifiers);
	}

	@Override
	public boolean charTyped(char chr, int modifiers) {
		if (searchField != null && searchField.charTyped(chr, modifiers)) {
			return true;
		}
		return super.charTyped(chr, modifiers);
	}
}
