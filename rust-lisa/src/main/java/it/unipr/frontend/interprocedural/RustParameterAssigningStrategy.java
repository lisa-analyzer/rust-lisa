package it.unipr.frontend.interprocedural;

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
import it.unive.lisa.program.cfg.Parameter;
import it.unive.lisa.program.cfg.statement.call.Call;
import it.unive.lisa.program.cfg.statement.call.Call.CallType;
import it.unive.lisa.program.language.parameterassignment.ParameterAssigningStrategy;
import it.unive.lisa.symbolic.SymbolicExpression;
import it.unive.lisa.symbolic.heap.HeapReference;
import it.unive.lisa.symbolic.value.OutOfScopeIdentifier;
import it.unive.lisa.symbolic.value.Variable;
import it.unive.lisa.type.ReferenceType;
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
				HeapReference ref = new HeapReference(new ReferenceType(formal.getStaticType()), exp,
						call.getLocation());
				AnalysisState<A> referenceState = analysis.smallStepSemantics(callState, ref, call);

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

		for (SymbolicExpression exp : actual)
			if (formal.getStaticType().isInMemoryType()) {
				Variable formalVariable = new Variable(new ReferenceType(formal.getStaticType()),
						formal.getName(), formal.getAnnotations(), formal.getLocation());
				result = result.lub(analysis.assign(state, formalVariable, exp, call));
			} else
				result = result.lub(analysis.assign(state, formal.toSymbolicVariable(), exp, call));

		return result;
	}
}
