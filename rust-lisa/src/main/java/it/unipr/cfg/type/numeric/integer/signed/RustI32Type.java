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
 * Unique instance of the Rust i32 type.
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustI32Type implements NumericType, RustType {

	/**
	 * The unique instance of this type.
	 */
	public static final RustI32Type INSTANCE = new RustI32Type();

	/**
	 * Yields the singleton instance based on mutability.
	 * 
	 * @return the correct instance based on the type mutability
	 */
	public static RustI32Type getInstance() {
		return INSTANCE;
	}

	private RustI32Type() {
	}

	@Override
	public boolean canBeAssignedTo(Type other) {
		// a value can be also the receiver of a trait implemented for its type
		return other instanceof RustI32Type || other instanceof Untyped
				|| other instanceof RustTraitType && ((RustTraitType) other).isImplementedBy(this);
	}

	@Override
	public Type commonSupertype(Type other) {
		// Rust cast ought to be explicit by design
		// https://doc.rust-lang.org/rust-by-example/types/cast.html
		if (other instanceof RustI32Type)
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

	@Override
	public int getNBits() {
		return 32;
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
		return obj instanceof RustI32Type;
	}

	@Override
	public int hashCode() {
		return RustI32Type.class.getName().hashCode();
	}

	@Override
	public String toString() {
		return "i32";
	}

	@Override
	public boolean isCopiable() {
		return true;
	}
}
