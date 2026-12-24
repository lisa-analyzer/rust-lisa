package it.unipr.frontend.interprocedural;

import it.unipr.cfg.RustTyper;
import it.unipr.cfg.type.composite.RustReferenceType;
import it.unipr.cfg.type.primitive.RustType;
import it.unive.lisa.analysis.AbstractDomain;
import it.unive.lisa.analysis.AbstractLattice;
import it.unive.lisa.analysis.Analysis;
import it.unive.lisa.analysis.AnalysisState;
import it.unive.lisa.analysis.SemanticException;
import it.unive.lisa.analysis.StatementStore;
import it.unive.lisa.interprocedural.InterproceduralAnalysis;
import it.unive.lisa.lattices.ExpressionSet;
import it.unive.lisa.lattices.heap.allocations.AllocationSite;
import it.unive.lisa.program.cfg.Parameter;
import it.unive.lisa.program.cfg.ProgramPoint;
import it.unive.lisa.program.cfg.statement.call.Call;
import it.unive.lisa.program.cfg.statement.call.Call.CallType;
import it.unive.lisa.program.language.parameterassignment.ParameterAssigningStrategy;
import it.unive.lisa.symbolic.SymbolicExpression;
import it.unive.lisa.symbolic.heap.AccessChild;
import it.unive.lisa.symbolic.heap.HeapDereference;
import it.unive.lisa.symbolic.heap.HeapReference;
import it.unive.lisa.symbolic.value.MemoryPointer;
import it.unive.lisa.symbolic.value.OutOfScopeIdentifier;
import it.unive.lisa.symbolic.value.Variable;
import it.unive.lisa.type.ReferenceType;
import java.util.ArrayList;
import java.util.List;
import org.apache.commons.lang3.tuple.Pair;

/**
 * Implementation of the parameter assigning strategy for Rust.
 * 
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustParameterAssigningStrategy implements ParameterAssigningStrategy {

	/**
	 * The singleton instance of this class.
	 */
	public static final RustParameterAssigningStrategy INSTANCE = new RustParameterAssigningStrategy();

	private RustParameterAssigningStrategy() {
		// Blank
	}

	@Override
	public <A extends AbstractLattice<A>, D extends AbstractDomain<A>> Pair<AnalysisState<A>, ExpressionSet[]> prepare(
			Call call,
			AnalysisState<A> callState,
			InterproceduralAnalysis<A, D> interprocedural,
			StatementStore<A> expressions,
			Parameter[] formals,
			ExpressionSet[] actuals)
			throws SemanticException {
		Analysis<A, D> analysis = interprocedural.getAnalysis();
		AnalysisState<A> result;

		// if it is an instance call, we need check the first parameter
		// that corresponds to the callee of the instance call
		if (call.getCallType() == CallType.INSTANCE) {

			Parameter formal = formals[0];
			ExpressionSet actual = actuals[0];
			AnalysisState<A> prepared = callState.bottomExecution();

			for (SymbolicExpression exp : actual) {
				exp = unscopePointer(exp, call);
				AnalysisState<A> referenceState;
				List<AllocationSite> locations = formal.getStaticType() instanceof RustReferenceType
						? locationsOf(analysis, callState, exp, call)
						: List.of();
				if (!locations.isEmpty()) {
					// &self or &mut self on a receiver stored in memory (e.g.,
					// the cell of a local variable, or a field as in
					// self.q.m()): self points to it, as for &x (see
					// RustRefExpression), while a heap reference would yield
					// the pointer it contains (e.g., the one to a struct
					// value, that LiSA copies when assigned)
					referenceState = callState.bottomExecution();
					for (AllocationSite location : locations)
						referenceState = referenceState.lub(analysis.smallStepSemantics(callState,
								new MemoryPointer(formal.getStaticType(), location, call.getLocation()), call));
				} else {
					HeapReference ref = new HeapReference(new ReferenceType(formal.getStaticType()), exp,
							call.getLocation());
					referenceState = analysis.smallStepSemantics(callState, ref, call);
				}

				for (SymbolicExpression e : referenceState.getExecutionExpressions()) {
					Variable formalId = new Variable(new ReferenceType(formal.getStaticType()), formal.getName(),
							formal.getAnnotations(), formal.getLocation());
					prepared = prepared.lub(analysis.assign(callState, formalId, e, call));
				}
			}

			// all the others formals
			for (int i = 1; i < formals.length; i++)
				prepared = assign(analysis, call, prepared, formals[i], actuals[i]);

			result = prepared;
		} else {
			// prepare the state for the call: assign the value to each
			// parameter
			AnalysisState<A> prepared = callState;

			for (int i = 0; i < formals.length; i++)
				prepared = assign(analysis, call, prepared, formals[i], actuals[i]);

			result = prepared;
		}

		// forget actuals that are Variables and does not have RustReferenceType
		for (int i = 0; i < formals.length; ++i)
			if (!(formals[i].getStaticType() instanceof RustReferenceType))
				for (ExpressionSet actualSet : actuals)
					for (SymbolicExpression actualElement : actualSet)
						if (actualElement instanceof OutOfScopeIdentifier) {
							boolean noneCopiable = analysis.getRuntimeTypesOf(callState, actualElement, call).stream()
									.map(t -> t instanceof ReferenceType && !(t instanceof RustReferenceType)
											? ((ReferenceType) t).getInnerType()
											: t)
									.allMatch(t -> t instanceof RustType && !((RustType) t).isCopiable());

							if (noneCopiable)
								result = result.forgetIdentifier((OutOfScopeIdentifier) actualElement, call);
						}

		// as LiSA's own strategies do, we remove expressions from the stack
		result = result.withExecutionExpressions(new ExpressionSet());
		return Pair.of(result, actuals);
	}

	/**
	 * Yields the memory locations of a receiver: the memory cell of a local
	 * variable (see {@link it.unipr.cfg.expression.RustVariableRef}), or the
	 * locations of a field (e.g., {@code self.q}) or of a dereferenced pointer
	 * (e.g., {@code *r}). The locations of any other receiver (e.g., a
	 * parameter, that holds a pointer) are empty.
	 */
	private static <A extends AbstractLattice<A>, D extends AbstractDomain<A>> List<AllocationSite> locationsOf(
			Analysis<A, D> analysis,
			AnalysisState<A> state,
			SymbolicExpression receiver,
			ProgramPoint pp)
			throws SemanticException {
		List<AllocationSite> locations = new ArrayList<>();
		if (receiver instanceof AllocationSite)
			locations.add((AllocationSite) receiver);
		else if (receiver instanceof AccessChild || receiver instanceof HeapDereference)
			for (SymbolicExpression rewritten : analysis.rewrite(state, receiver, pp))
				if (rewritten instanceof AllocationSite)
					locations.add((AllocationSite) rewritten);
		return locations;
	}

	/**
	 * Assigns the given actual parameter to the given formal one: formals of
	 * in-memory type hold a reference to the value.
	 */
	private static <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> assign(
			Analysis<A, D> analysis,
			Call call,
			AnalysisState<A> state,
			Parameter formal,
			ExpressionSet actual)
			throws SemanticException {
		AnalysisState<A> result = state.bottomExecution();

		for (SymbolicExpression exp : actual) {
			// a literal without a suffix has the type of the formal (e.g.,
			// 2.5 in f(2.5) with f(x: f32))
			exp = RustTyper.typeLiterals(unscopePointer(exp, call), formal.getStaticType());
			if (formal.getStaticType().isInMemoryType()) {
				Variable formalVariable = new Variable(new ReferenceType(formal.getStaticType()),
						formal.getName(), formal.getAnnotations(), formal.getLocation());
				result = result.lub(analysis.assign(state, formalVariable, exp, call));
			} else
				result = result.lub(analysis.assign(state, formal.toSymbolicVariable(), exp, call));
		}

		return result;
	}

	/**
	 * Removes the scope of the call from an actual parameter that is a pointer
	 * to a memory location (e.g., {@code &x}, see
	 * {@link it.unipr.cfg.expression.RustVariableRef}). Pointers are scoped as
	 * all the other identifiers, but the memory locations they point to are
	 * not: the pointer must reach the callee as it is, otherwise the callee
	 * would not know where it points to.
	 * 
	 * @param exp the actual parameter
	 * @param pp  the program point of the call
	 * 
	 * @return the pointer without the scope, if {@code exp} is a scoped
	 *             pointer, {@code exp} otherwise
	 * 
	 * @throws SemanticException if something goes wrong while removing the
	 *                               scope
	 */
	private static SymbolicExpression unscopePointer(SymbolicExpression exp, ProgramPoint pp)
			throws SemanticException {
		SymbolicExpression inner = exp;
		while (inner instanceof OutOfScopeIdentifier)
			inner = ((OutOfScopeIdentifier) inner).popScope(((OutOfScopeIdentifier) inner).getScope(), pp);
		return inner instanceof MemoryPointer ? inner : exp;
	}
}
