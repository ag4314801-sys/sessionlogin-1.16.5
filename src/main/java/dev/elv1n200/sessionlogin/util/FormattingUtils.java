package dev.elv1n200.sessionlogin.util;

import net.minecraft.text.LiteralText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public final class FormattingUtils {

	private FormattingUtils() {
	}

	/** Wrap text in Minecraft's scrambling "magic text" effect for flair. */
	public static Text surroundWithObfuscated(Text baseText, int count) {
		Style baseStyle = baseText.getStyle();
		Style obfStyle = baseStyle.withFormatting(Formatting.OBFUSCATED);
		int n = Math.max(0, count);
		StringBuilder sb = new StringBuilder(n);
		for (int i = 0; i < n; i++) {
			sb.append('@');
		}
		String padding = sb.toString();

		return new LiteralText("")
				.append(new LiteralText(padding + " ").setStyle(obfStyle))
				.append(baseText.shallowCopy().setStyle(baseStyle))
				.append(new LiteralText(" " + padding).setStyle(obfStyle));
	}
}
