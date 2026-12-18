package it.unipr.cfg.expression.literal;

import it.unipr.cfg.type.numeric.integer.RustUnconstrainedInt;
import it.unive.lisa.program.cfg.CFG;
import it.unive.lisa.program.cfg.CodeLocation;
import it.unive.lisa.program.cfg.statement.literal.Literal;
import it.unive.lisa.type.Type;

/**
 * Rust integer literal. Its value is an {@link Integer}, a {@link Long} or a
 * {@link java.math.BigInteger}, the smallest that holds it, and its type is the
 * one of its suffix (e.g., {@code u8} for {@code 5u8}), if any.
 * 
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustInteger extends Literal<Number> {

	/**
	 * Builds an integer literal with no suffix.
	 * 
	 * @param cfg      the {@link CFG} where this literal lies
	 * @param location the location where this literal is defined
	 * @param value    the integer value
	 */
	public RustInteger(CFG cfg, CodeLocation location, Number value) {
		this(cfg, location, value, RustUnconstrainedInt.getInstance());
	}

	/**
	 * Builds the integer literal.
	 * 
	 * @param cfg      the {@link CFG} where this literal lies
	 * @param location the location where this literal is defined
	 * @param value    the integer value
	 * @param type     the type of the literal
	 */
	public RustInteger(CFG cfg, CodeLocation location, Number value, Type type) {
		super(cfg, location, value, type);
	}
}