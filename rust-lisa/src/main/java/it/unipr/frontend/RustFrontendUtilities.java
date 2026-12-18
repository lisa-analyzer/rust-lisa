package it.unipr.frontend;

import it.unipr.rust.antlr.RustBaseVisitor;
import it.unive.lisa.program.SourceCodeLocation;
import java.math.BigInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.antlr.v4.runtime.ParserRuleContext;
import org.antlr.v4.runtime.tree.TerminalNode;

/**
 * Utility class useful in multiple {@link RustBaseVisitor}.
 */
public class RustFrontendUtilities {

	/**
	 * Yields the line position of a parse rule.
	 * 
	 * @param ctx the parse rule
	 * 
	 * @return yields the line position of a parse rule
	 */
	static public int getLine(ParserRuleContext ctx) {
		return ctx.getStart().getLine();
	}

	/**
	 * Yields the line position of a terminal node.
	 * 
	 * @param ctx the terminal node
	 * 
	 * @return yields the line position of a terminal node
	 */
	static public int getLine(TerminalNode ctx) {
		return ctx.getSymbol().getLine();
	}

	/**
	 * Yields the column position of a parse rule.
	 * 
	 * @param ctx the parse rule
	 * 
	 * @return yields the column position of a parse rule
	 */
	static public int getCol(ParserRuleContext ctx) {
		return ctx.getStop().getCharPositionInLine();
	}

	/**
	 * Yields the column position of a terminal node.
	 * 
	 * @param ctx the terminal node
	 * 
	 * @return yields the column position of a terminal node
	 */
	static public int getCol(TerminalNode ctx) {
		return ctx.getSymbol().getCharPositionInLine();
	}

	/**
	 * Yields the source code location of a parse rule.
	 * 
	 * @param ctx      the parsing rule context
	 * @param filePath the parsing file name
	 * 
	 * @return yields the source code location of a parse rule
	 */
	static public SourceCodeLocation locationOf(ParserRuleContext ctx, String filePath) {
		return new SourceCodeLocation(filePath, getLine(ctx), getCol(ctx));
	}

	/**
	 * The type suffix of an integer literal (e.g., {@code u8} in {@code 5u8}).
	 */
	private static final Pattern INTEGER_SUFFIX = Pattern.compile("[ui](8|16|32|64|128|size)$");

	/**
	 * The type suffix of a float literal (e.g., {@code f32} in {@code 1.5f32}).
	 */
	private static final Pattern FLOAT_SUFFIX = Pattern.compile("f(32|64)$");

	/**
	 * Yields the type suffix of an integer literal (e.g., {@code u8} for
	 * {@code 5u8}), if any.
	 * 
	 * @param literal the text of the literal
	 * 
	 * @return the suffix of the literal, or {@code null} if it has none
	 */
	static public String integerSuffix(String literal) {
		Matcher suffix = INTEGER_SUFFIX.matcher(literal);
		return suffix.find() ? suffix.group() : null;
	}

	/**
	 * Yields the value of an integer literal, in any base, with underscores and
	 * a type suffix (e.g., {@code 1_000}, {@code 0xff}, {@code 0o17},
	 * {@code 0b101} or {@code 5u8}): an {@link Integer} if it fits, else a
	 * {@link Long} if it fits, else a {@link BigInteger}.
	 * 
	 * @param literal the text of the literal
	 * 
	 * @return the value of the literal
	 * 
	 * @throws NumberFormatException if {@code literal} is not an integer
	 *                                   literal
	 */
	static public Number integerValue(String literal) {
		String suffix = integerSuffix(literal);
		String digits = suffix == null ? literal : literal.substring(0, literal.length() - suffix.length());
		digits = digits.replace("_", "");

		int radix = 10;
		if (digits.startsWith("0x"))
			radix = 16;
		else if (digits.startsWith("0o"))
			radix = 8;
		else if (digits.startsWith("0b"))
			radix = 2;
		if (radix != 10)
			digits = digits.substring(2);

		BigInteger value = new BigInteger(digits, radix);
		if (value.bitLength() < Integer.SIZE)
			return value.intValue();
		if (value.bitLength() < Long.SIZE)
			return value.longValue();
		return value;
	}

	/**
	 * Yields the type suffix of a float literal (e.g., {@code f32} for
	 * {@code 1.5f32}), if any.
	 * 
	 * @param literal the text of the literal
	 * 
	 * @return the suffix of the literal, or {@code null} if it has none
	 */
	static public String floatSuffix(String literal) {
		Matcher suffix = FLOAT_SUFFIX.matcher(literal);
		return suffix.find() ? suffix.group() : null;
	}

	/**
	 * Yields the value of a float literal, with underscores and a type suffix
	 * (e.g., {@code 1_000.5} or {@code 1.5f32}).
	 * 
	 * @param literal the text of the literal
	 * 
	 * @return the value of the literal
	 */
	static public Float floatValue(String literal) {
		String suffix = floatSuffix(literal);
		String digits = suffix == null ? literal : literal.substring(0, literal.length() - suffix.length());
		return Float.parseFloat(digits.replace("_", ""));
	}

	/**
	 * Yields the code point of a char literal, resolving its escape (e.g.,
	 * {@code 'a'}, {@code '\n'}, {@code '\x7F'} or a unicode escape such as
	 * {@code u{1F600}} after a backslash).
	 * 
	 * @param literal the text of the literal, quotes included
	 * 
	 * @return the code point of the literal
	 */
	static public int charValue(String literal) {
		return unescape(literal.substring(1, literal.length() - 1)).codePointAt(0);
	}

	/**
	 * Yields the value of a string literal: the text between the quotes, with
	 * its escapes resolved (e.g., {@code "a\"b"} is {@code a"b}), or, for a raw
	 * string, the text between the quotes as it is (e.g., {@code r#"a\"b"#} is
	 * {@code a\"b}).
	 * 
	 * @param literal the text of the literal, quotes included
	 * 
	 * @return the value of the literal
	 */
	static public String stringValue(String literal) {
		if (literal.startsWith("r")) {
			// r, then as many # before the opening quote as after the closing
			// one
			int hashes = literal.indexOf('"') - 1;
			return literal.substring(hashes + 2, literal.length() - hashes - 1);
		}

		return unescape(literal.substring(1, literal.length() - 1));
	}

	/**
	 * Resolves the escapes of the body of a char or string literal: a backslash
	 * followed by {@code n}, {@code r}, {@code t}, {@code 0}, a backslash, a
	 * quote or a double quote, by {@code x} and two hexadecimal digits, by
	 * {@code u} and a hexadecimal code point between braces, or by a newline,
	 * that is skipped with the whitespace following it.
	 * 
	 * @param body the text between the quotes of the literal
	 * 
	 * @return the characters denoted by {@code body}
	 */
	private static String unescape(String body) {
		StringBuilder result = new StringBuilder();
		int i = 0;
		while (i < body.length()) {
			char c = body.charAt(i++);
			if (c != '\\') {
				result.append(c);
				continue;
			}

			char escape = body.charAt(i++);
			switch (escape) {
			case 'n':
				result.append('\n');
				break;
			case 'r':
				result.append('\r');
				break;
			case 't':
				result.append('\t');
				break;
			case '0':
				result.append('\0');
				break;
			case 'x':
				result.append((char) Integer.parseInt(body.substring(i, i + 2), 16));
				i += 2;
				break;
			case 'u':
				int close = body.indexOf('}', i);
				result.appendCodePoint(Integer.parseInt(body.substring(i + 1, close), 16));
				i = close + 1;
				break;
			case '\r':
			case '\n':
				// line continuation (strings only)
				while (i < body.length() && Character.isWhitespace(body.charAt(i)))
					i++;
				break;
			default:
				// a backslash, a quote or a double quote
				result.append(escape);
			}
		}

		return result.toString();
	}
}
