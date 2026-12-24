package it.unipr.cfg.expression.literal;

import it.unipr.cfg.type.numeric.floating.RustUnconstrainedFloat;
import it.unive.lisa.program.cfg.CFG;
import it.unive.lisa.program.cfg.CodeLocation;
import it.unive.lisa.program.cfg.statement.literal.Literal;
import it.unive.lisa.type.Type;

/**
 * Rust float literal. Its type is the one of its suffix (e.g., {@code f32} for
 * {@code 1.5f32}), if any, and its value is the nearest one of that type, while
 * the value of a literal without a suffix is the exact one of its digits, whose
 * nearest value depends on the type inferred for it (see
 * {@link it.unipr.frontend.RustFrontendUtilities#floatValue(String)}).
 * 
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustFloat extends Literal<Number> {

	/**
	 * Build a float literal with no suffix.
	 * 
	 * @param cfg      the {@link CFG} where this literal lies
	 * @param location the location where this literal is defined
	 * @param value    the float value
	 */
	public RustFloat(CFG cfg, CodeLocation location, Number value) {
		this(cfg, location, value, RustUnconstrainedFloat.getInstance());
	}

	/**
	 * Build the float literal.
	 * 
	 * @param cfg      the {@link CFG} where this literal lies
	 * @param location the location where this literal is defined
	 * @param value    the float value
	 * @param type     the type of the literal
	 */
	public RustFloat(CFG cfg, CodeLocation location, Number value, Type type) {
		super(cfg, location, value, type);
	}
}