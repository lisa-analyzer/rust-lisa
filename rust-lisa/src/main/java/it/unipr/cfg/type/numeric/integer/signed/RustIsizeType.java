package it.unipr.cfg.type.numeric.integer.signed;

import it.unipr.cfg.type.composite.RustTraitType;
import it.unipr.cfg.type.numeric.integer.RustUnconstrainedInt;
import it.unipr.cfg.type.primitive.RustType;
import it.unive.lisa.type.NumericType;
import it.unive.lisa.type.Type;
import it.unive.lisa.type.TypeSystem;
import it.unive.lisa.type.Untyped;
import java.util.Collections;
import java.util.Set;

/**
 * Unique instance of the Rust isize type.
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustIsizeType implements NumericType, RustType {

	/**
	 * The unique instance of this type.
	 */
	public static final RustIsizeType INSTANCE = new RustIsizeType();

	/**
	 * Yields the singleton instance.
	 * 
	 * @return the singleton instance
	 */
	public static RustIsizeType getInstance() {
		return INSTANCE;
	}

	private RustIsizeType() {
	}

	@Override
	public boolean canBeAssignedTo(Type other) {
		// a value can be also the receiver of a trait implemented for its type
		return other instanceof RustIsizeType || other instanceof Untyped
				|| other instanceof RustTraitType && ((RustTraitType) other).isImplementedBy(this);
	}

	@Override
	public Type commonSupertype(Type other) {
		// Rust cast ought to be explicit by design
		// https://doc.rust-lang.org/rust-by-example/types/cast.html
		if (other instanceof RustIsizeType)
			return other;
		else if (other instanceof RustUnconstrainedInt)
			return this;
		else
			return Untyped.INSTANCE;
	}

	@Override
	public Set<Type> allInstances(TypeSystem types) {
		return Collections.singleton(INSTANCE);
	}

	/**
	 * {@inheritDoc} Pointer-sized: 64 bits on 64-bit targets, 32 bits on 32-bit
	 * ones (see {@link #is32Bits()}).
	 */
	@Override
	public int getNBits() {
		return 64;
	}

	@Override
	public boolean is32Bits() {
		return true;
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
		return obj instanceof RustIsizeType;
	}

	@Override
	public int hashCode() {
		return RustIsizeType.class.getName().hashCode();
	}

	@Override
	public String toString() {
		return "isize";
	}

	@Override
	public boolean isCopiable() {
		return true;
	}
}
