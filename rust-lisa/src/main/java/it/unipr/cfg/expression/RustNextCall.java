package it.unipr.cfg.expression;

import it.unipr.cfg.type.composite.RustArrayType;
import it.unipr.cfg.type.composite.RustReferenceType;
import it.unipr.cfg.type.numeric.integer.unsigned.RustUsizeType;
import it.unipr.cfg.type.primitive.RustCharType;
import it.unipr.frontend.RustFrontend;
import it.unive.lisa.analysis.AbstractDomain;
import it.unive.lisa.analysis.AbstractLattice;
import it.unive.lisa.analysis.Analysis;
import it.unive.lisa.analysis.AnalysisState;
import it.unive.lisa.analysis.SemanticException;
import it.unive.lisa.analysis.StatementStore;
import it.unive.lisa.interprocedural.InterproceduralAnalysis;
import it.unive.lisa.lattices.ExpressionSet;
import it.unive.lisa.program.cfg.CFG;
import it.unive.lisa.program.cfg.CodeLocation;
import it.unive.lisa.program.cfg.statement.Expression;
import it.unive.lisa.program.cfg.statement.call.UnresolvedCall;
import it.unive.lisa.symbolic.SymbolicExpression;
import it.unive.lisa.symbolic.heap.AccessChild;
import it.unive.lisa.symbolic.heap.HeapDereference;
import it.unive.lisa.symbolic.value.Constant;
import it.unive.lisa.type.ReferenceType;
import it.unive.lisa.type.Type;
import it.unive.lisa.type.Untyped;
import java.util.Set;

/**
 * The call to {@code next()} on the iterator of a {@code for} loop (e.g.,
 * {@code for e in w { ... }}, where the iterator is a copy of {@code w}). The
 * iterator of an array of numbers, booleans or characters (e.g.,
 * {@code w: [i32; 3]}) yields its elements, so that the result is any of them
 * (e.g., {@code e} is in {@code [1, 3]} with {@code w = [1, 2, 3]}), while the
 * end of the sequence (i.e., {@code None}) is the false branch of the guard of
 * the loop, that is always feasible. The call is otherwise resolved as any
 * other one (e.g., the {@code next()} of an iterator implemented in the crate,
 * or the one of an array of structs, whose copies do not keep their elements).
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 */
public class RustNextCall extends UnresolvedCall {

	/**
	 * Builds the call.
	 *
	 * @param cfg      the cfg that this call belongs to
	 * @param location the location where this call is defined
	 * @param iterator the iterator of the loop
	 */
	public RustNextCall(CFG cfg, CodeLocation location, Expression iterator) {
		super(cfg, location, CallType.INSTANCE, "", "next", RustFrontend.EVALUATION_ORDER, Untyped.INSTANCE,
				iterator);
	}

	@Override
	public <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> forwardSemanticsAux(
			InterproceduralAnalysis<A, D> interprocedural,
			AnalysisState<A> state,
			ExpressionSet[] params,
			StatementStore<A> expressions)
			throws SemanticException {
		Analysis<A, D> analysis = interprocedural.getAnalysis();
		AnalysisState<A> result = state.bottomExecution();
		for (SymbolicExpression iterator : params[0]) {
			RustArrayType array = arrayOf(analysis.getRuntimeTypesOf(state, iterator, this));
			if (array == null)
				return super.forwardSemanticsAux(interprocedural, state, params, expressions);

			for (int i = 0; i < array.getLength(); i++) {
				Constant index = new Constant(RustUsizeType.getInstance(), i, getLocation());
				AccessChild element = new AccessChild(Untyped.INSTANCE,
						new HeapDereference(array.getInnerType(), iterator, getLocation()), index, getLocation());
				AnalysisState<A> read = analysis.smallStepSemantics(state, element, this);
				for (SymbolicExpression value : read.getExecutionExpressions()) {
					Set<Type> types = analysis.getRuntimeTypesOf(read, value, this);
					if (types.isEmpty() || !types.stream().allMatch(RustNextCall::isScalar))
						return super.forwardSemanticsAux(interprocedural, state, params, expressions);
				}
				result = result.lub(read);
			}
		}

		return result;
	}

	/**
	 * Yields whether a value of the given type is stored in the cell of an
	 * element, rather than pointed to by it.
	 * 
	 * @param type the type
	 * 
	 * @return whether {@code type} is a numeric, boolean or character type
	 */
	private static boolean isScalar(Type type) {
		return type.isNumericType() || type.isBooleanType() || type instanceof RustCharType;
	}

	/**
	 * Yields the type of the array that an iterator is a copy of, if all its
	 * runtime types are the same array type with at least one element.
	 *
	 * @param types the runtime types of the iterator
	 *
	 * @return the array type, or {@code null} if the iterator might not be an
	 *             array, or if it might be an empty one
	 */
	private static RustArrayType arrayOf(Set<Type> types) {
		RustArrayType array = null;
		for (Type type : types) {
			// the value of an array is a pointer to its memory, while a Rust
			// reference to it (e.g., for e in &w) yields references
			Type value = type instanceof ReferenceType && !(type instanceof RustReferenceType)
					? ((ReferenceType) type).getInnerType()
					: type;
			if (!(value instanceof RustArrayType) || ((RustArrayType) value).getLength() == 0
					|| (array != null && !array.equals(value)))
				return null;
			array = (RustArrayType) value;
		}

		return array;
	}
}
