package it.unipr.cfg.type.numeric.integer;

import it.unipr.cfg.type.primitive.RustType;
import it.unive.lisa.type.NumericType;
import it.unive.lisa.type.Type;
import it.unive.lisa.type.TypeSystem;
import it.unive.lisa.type.Untyped;
import java.util.Collections;
import java.util.Set;

/**
 * Unique instance of the Rust integer literal type. This class is mainly used
 * for literal parsing, since the documentation states that a literal could have
 * an unkown type until it is constrained.
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustUnconstrainedInt implements NumericType, RustType {

	private static final RustUnconstrainedInt INSTANCE = new RustUnconstrainedInt();

	/**
	 * Yields the singleton instance.
	 * 
	 * @return the singleton instance
	 */
	public static RustUnconstrainedInt getInstance() {
		return INSTANCE;
	}

	private RustUnconstrainedInt() {
	}

	@Override
	public boolean canBeAssignedTo(Type other) {
		if (other.isUntyped())
			return true;
		if (other.isNumericType())
			if (((NumericType) other).isIntegral())
				return true;

		return false;
	}

	@Override
	public Type commonSupertype(Type other) {
		if (other.isNumericType())
			if (((NumericType) other).isIntegral())
				return other;

		return Untyped.INSTANCE;
	}

	@Override
	public Set<Type> allInstances(TypeSystem types) {
		return Collections.singleton(INSTANCE);
	}

	/**
	 * An unconstrained integer literal has no fixed size: combined with a sized
	 * numeric type, it takes the size of that type.
	 * 
	 * @return 0, as this type has no fixed size
	 */
	@Override
	public int getNBits() {
		return 0;
	}

	@Override
	public boolean isUnsigned() {
		return false;
	}

	@Override
	public boolean isIntegral() {
		return true;
	}

	@Override
	public boolean equals(Object obj) {
		return obj instanceof RustUnconstrainedInt;
	}

	@Override
	public int hashCode() {
		return RustUnconstrainedInt.class.getName().hashCode();
	}

	@Override
	public String toString() {
		return "unconstrained int";
	}

	@Override
	public boolean isCopiable() {
		return true;
	}
}
