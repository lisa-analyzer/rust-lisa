package it.unipr.cfg.type.numeric.floating;

import it.unipr.cfg.type.composite.RustTraitType;
import it.unipr.cfg.type.primitive.RustType;
import it.unive.lisa.type.NumericType;
import it.unive.lisa.type.Type;
import it.unive.lisa.type.TypeSystem;
import it.unive.lisa.type.Untyped;
import java.util.Collections;
import java.util.Set;

/**
 * Unique instance of the Rust f32 type.
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustF32Type implements NumericType, RustType {

	/**
	 * The unique instance of this type.
	 */
	public static final RustF32Type INSTANCE = new RustF32Type();

	/**
	 * Yields the singleton instance.
	 * 
	 * @return the singleton instance
	 */
	public static RustF32Type getInstance() {
		return INSTANCE;
	}

	private RustF32Type() {
	}

	@Override
	public boolean canBeAssignedTo(Type other) {
		// a value can be also the receiver of a trait implemented for its type
		return other instanceof RustF32Type || other instanceof Untyped
				|| other instanceof RustTraitType && ((RustTraitType) other).isImplementedBy(this);
	}

	@Override
	public Type commonSupertype(Type other) {
		// Rust cast ought to be explicit by design
		// https://doc.rust-lang.org/rust-by-example/types/cast.html
		if (other instanceof RustF32Type)
			return other;
		else if (other instanceof RustUnconstrainedFloat)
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
		return false;
	}

	@Override
	public boolean equals(Object obj) {
		return obj instanceof RustF32Type;
	}

	@Override
	public int hashCode() {
		return RustF32Type.class.getName().hashCode();
	}

	@Override
	public String toString() {
		return "f32";
	}

	@Override
	public boolean isCopiable() {
		return true;
	}
}
