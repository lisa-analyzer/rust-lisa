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
 * Unique instance of the Rust f64 type.
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustF64Type implements NumericType, RustType {

	/**
	 * The unique instance of this type.
	 */
	public static final RustF64Type INSTANCE = new RustF64Type();

	/**
	 * Yields the singleton instance.
	 * 
	 * @return the singleton instance
	 */
	public static RustF64Type getInstance() {
		return INSTANCE;
	}

	private RustF64Type() {
	}

	@Override
	public boolean canBeAssignedTo(Type other) {
		// a value can be also the receiver of a trait implemented for its type
		return other instanceof RustF64Type || other instanceof Untyped
				|| other instanceof RustTraitType && ((RustTraitType) other).isImplementedBy(this);
	}

	@Override
	public Type commonSupertype(Type other) {
		// Rust cast ought to be explicit by design
		// https://doc.rust-lang.org/rust-by-example/types/cast.html
		if (other instanceof RustF64Type)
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
		return 64;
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
		return obj instanceof RustF64Type;
	}

	@Override
	public int hashCode() {
		return RustF64Type.class.getName().hashCode();
	}

	@Override
	public String toString() {
		return "f64";
	}

	@Override
	public boolean isCopiable() {
		return true;
	}
}
