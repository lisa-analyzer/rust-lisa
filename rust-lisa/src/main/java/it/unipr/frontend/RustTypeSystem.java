package it.unipr.frontend;

import it.unipr.cfg.type.numeric.integer.RustUnconstrainedInt;
import it.unipr.cfg.type.numeric.integer.signed.RustI32Type;
import it.unipr.cfg.type.numeric.integer.unsigned.RustU8Type;
import it.unipr.cfg.type.primitive.RustBooleanType;
import it.unipr.cfg.type.primitive.RustCharType;
import it.unipr.cfg.type.primitive.RustStrType;
import it.unipr.frontend.interprocedural.RustParameterMatchingStrategy;
import it.unive.lisa.type.BooleanType;
import it.unive.lisa.type.CharacterType;
import it.unive.lisa.type.NumericType;
import it.unive.lisa.type.StringType;
import it.unive.lisa.type.Type;
import it.unive.lisa.type.TypeSystem;
import java.util.Set;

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
	 * {@inheritDoc} In Rust, {@code as} also converts a number, a boolean or a
	 * character to any numeric type (e.g., {@code 3.7 as i32}), and a
	 * {@code u8} to a character.
	 */
	@Override
	public Set<Type> convert(Set<Type> types, Set<Type> tokens) {
		Set<Type> result = super.convert(types, tokens);
		for (Type token : tokens)
			if (token.isTypeTokenType())
				for (Type target : token.asTypeTokenType().getTypes())
					for (Type type : types)
						if (convertible(type, target))
							result.add(target);
		return result;
	}

	private static boolean convertible(Type type, Type target) {
		if (target.isNumericType())
			return type.isNumericType() || type.isBooleanType() || type.isCharacterType();
		if (target.isCharacterType())
			return type instanceof RustU8Type || type instanceof RustUnconstrainedInt;
		return false;
	}

	/**
	 * {@inheritDoc} As Rust has no overloading, the distance is always
	 * {@code 0}: the compatibility of the parameters of a call with the ones of
	 * its targets is checked by {@link RustParameterMatchingStrategy}.
	 */
	@Override
	public int distanceBetweenTypes(Type first, Type second) {
		// LiSA uses this distance to pick among overloaded targets of a call
		// that the matching strategy accepted, and it resolves non-instance
		// calls only to targets at distance zero: as Rust has no overloading,
		// every accepted target is a perfect match (note that the runtime
		// types of references to local variables are pointers to their
		// memory cells, see RustVariableRef, that are not assignable to the
		// formal types)
		return 0;
	}
}
