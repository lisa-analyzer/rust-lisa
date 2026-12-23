package it.unipr.frontend.interprocedural;

import it.unipr.cfg.type.composite.RustArrayType;
import it.unipr.cfg.type.composite.RustReferenceType;
import it.unipr.cfg.type.composite.RustSliceType;
import it.unipr.libraries.AutoDeref;
import it.unive.lisa.program.cfg.Parameter;
import it.unive.lisa.program.cfg.statement.Expression;
import it.unive.lisa.program.cfg.statement.call.Call;
import it.unive.lisa.program.cfg.statement.call.Call.CallType;
import it.unive.lisa.program.language.resolution.FixedOrderMatchingStrategy;
import it.unive.lisa.type.ReferenceType;
import it.unive.lisa.type.Type;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Implementation of the parameter matching strategy for Rust.
 * 
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustParameterMatchingStrategy extends FixedOrderMatchingStrategy {

	/**
	 * Singleton instance for {@link RustParameterMatchingStrategy}.
	 */
	public static final RustParameterMatchingStrategy INSTANCE = new RustParameterMatchingStrategy();

	private RustParameterMatchingStrategy() {
		// Blank
	}

	@Override
	public boolean matches(Call call, int pos, Parameter formal, Expression actual, Set<Type> types) {
		if (formal.getStaticType() instanceof RustSliceType) {
			// a reference to an array is coerced to a slice (e.g., &[i32; 3]
			// to &[i32])
			Type element = ((RustSliceType) formal.getStaticType()).getInnerType();
			for (Type type : types) {
				Type t = type;
				while (t instanceof ReferenceType)
					t = t.asReferenceType().getInnerType();
				if (t instanceof RustArrayType && (((RustArrayType) t).getInnerType().isUntyped()
						|| ((RustArrayType) t).getInnerType().canBeAssignedTo(element)))
					return true;
			}
		}

		Set<Type> runtimeTypesUnwrapped = types.stream().map(rt -> {
			Type t = rt;
			while (t instanceof ReferenceType && !(t instanceof RustReferenceType))
				t = t.asReferenceType().getInnerType();

			return t;
		}).collect(Collectors.toSet());

		if (pos == 0 && call.getCallType() == CallType.INSTANCE) {
			// Instance call case
			if (formal.getStaticType().isPointerType()) { // Formal is a
															// reference
				Type inner = formal.getStaticType().asPointerType().getInnerType();

				// any of the runtime type canBeAssignedTo inner type or runtime
				// type can be assigned to the formal static type (in case of
				// passing reference / pointers)
				return runtimeTypesUnwrapped.stream()
						.anyMatch(rt -> rt.canBeAssignedTo(inner) || rt.canBeAssignedTo(formal.getStaticType()))
						|| actual.getStaticType().canBeAssignedTo(formal.getStaticType());
			} else if (types.stream().anyMatch(rt -> rt.isPointerType()
					&& rt.asPointerType().getInnerType().canBeAssignedTo(formal.getStaticType()))) {
				// the runtime type is a pointer type and its inner type
				// canBeAssignedTo the formal type
				return true;
			} else if (formal.getStaticType().isNumericType() && types.stream()
					.anyMatch(rt -> AutoDeref.numericType(rt).canBeAssignedTo(formal.getStaticType()))) {
				// a method of a primitive type (e.g., abs of i32) called
				// through references to its receiver (e.g., r.abs(), with
				// r: &&i32), that are dereferenced automatically
				return true;
			} else if (formal.getStaticType().isUnitType()
					&& runtimeTypesUnwrapped.stream().anyMatch(t -> t.canBeAssignedTo(formal.getStaticType()))) {
				return true;
			}

			// simply check if any runtime type canBeAssignedTo the formal
			// static type
			return types.stream().anyMatch(rt -> rt.canBeAssignedTo(formal.getStaticType()))
					|| actual.getStaticType().canBeAssignedTo(formal.getStaticType());

		} else if (types.stream().anyMatch(rt -> rt.isPointerType()
				&& rt.asPointerType().getInnerType().canBeAssignedTo(formal.getStaticType()))) {
			// other call cases: runtime types is a pointer but
			return true;
		} else if (formal.getStaticType().isUnitType()
				&& runtimeTypesUnwrapped.stream().anyMatch(t -> t.canBeAssignedTo(formal.getStaticType()))) {
			return true;
		}

		// simply check if the types canBeAssignedTo
		return types.stream().anyMatch(rt -> rt.canBeAssignedTo(formal.getStaticType()))
				|| actual.getStaticType().canBeAssignedTo(formal.getStaticType());
	}

}
