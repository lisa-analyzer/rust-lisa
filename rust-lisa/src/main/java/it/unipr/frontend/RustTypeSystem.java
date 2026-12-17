package it.unipr.frontend;

import it.unipr.cfg.type.RustBooleanType;
import it.unipr.cfg.type.RustCharType;
import it.unipr.cfg.type.RustStrType;
import it.unipr.cfg.type.numeric.signed.RustI32Type;
import it.unive.lisa.type.BooleanType;
import it.unive.lisa.type.CharacterType;
import it.unive.lisa.type.NumericType;
import it.unive.lisa.type.StringType;
import it.unive.lisa.type.Type;
import it.unive.lisa.type.TypeSystem;
import it.unive.lisa.type.Untyped;

/**
 * Type system for rust.
 * 
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustTypeSystem extends TypeSystem {

	@Override
	public BooleanType getBooleanType() {
		return RustBooleanType.getInstance();
	}

	@Override
	public StringType getStringType() {
		return RustStrType.getInstance();
	}

	@Override
	public NumericType getIntegerType() {
		return RustI32Type.getInstance();
	}

	@Override
	public CharacterType getCharacterType() {
		return RustCharType.getInstance();
	}

	/**
	 * {@inheritDoc} In Rust, a reference ({@code &T}) can be taken to a value
	 * of any type.
	 */
	@Override
	public boolean canBeReferenced(Type type) {
		return true;
	}

	/**
	 * {@inheritDoc} Rust has no implicit conversions: the distance is {@code 0}
	 * for identical types (or when one of them is untyped), {@code 1} for other
	 * assignable types, and {@code -1} otherwise.
	 */
	@Override
	public int distanceBetweenTypes(Type first, Type second) {
		if (first instanceof Untyped || second instanceof Untyped || first.equals(second))
			return 0;
		if (second.canBeAssignedTo(first))
			return 1;
		return -1;
	}
}
