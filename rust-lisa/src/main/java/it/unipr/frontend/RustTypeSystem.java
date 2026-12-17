package it.unipr.frontend;

import it.unipr.cfg.type.numeric.integer.signed.RustI32Type;
import it.unipr.cfg.type.primitive.RustBooleanType;
import it.unipr.cfg.type.primitive.RustCharType;
import it.unipr.cfg.type.primitive.RustStrType;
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
	 * {@inheritDoc} As Rust has no overloading, the distance is {@code 0} when
	 * {@code second} can be assigned to {@code first} (or when one of them is
	 * untyped), and {@code -1} otherwise.
	 */
	@Override
	public int distanceBetweenTypes(Type first, Type second) {
		// LiSA uses this distance to pick among overloaded targets of a call:
		// Rust has no overloading, so every compatible type is a perfect
		// match (note that LiSA 1.0 resolves non-instance calls only to
		// targets at distance zero)
		if (first instanceof Untyped || second instanceof Untyped || second.canBeAssignedTo(first))
			return 0;
		return -1;
	}
}
