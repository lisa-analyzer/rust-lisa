package it.unipr.cfg.expression.literal;

import it.unipr.cfg.type.primitive.RustCharType;
import it.unive.lisa.program.cfg.CFG;
import it.unive.lisa.program.cfg.CodeLocation;
import it.unive.lisa.program.cfg.statement.literal.Literal;

/**
 * Rust char literal. Its value is the code point of the character (a Rust
 * {@code char} is a Unicode scalar value, that a Java {@code char} cannot hold
 * beyond the basic multilingual plane, e.g., the emoji ones).
 * 
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustChar extends Literal<Integer> {

	/**
	 * Build the char literal.
	 * 
	 * @param cfg      the {@link CFG} where this literal lies
	 * @param location the location where this literal is defined
	 * @param value    the code point of the character
	 */
	public RustChar(CFG cfg, CodeLocation location, int value) {
		super(cfg, location, value, RustCharType.getInstance());
	}

	@Override
	public String toString() {
		return "'" + Character.toString(getValue()) + "'";
	}
}
