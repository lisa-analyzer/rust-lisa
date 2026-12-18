package it.unipr.cfg.expression;

import it.unive.lisa.analysis.AbstractDomain;
import it.unive.lisa.analysis.AbstractLattice;
import it.unive.lisa.analysis.AnalysisState;
import it.unive.lisa.analysis.SemanticException;
import it.unive.lisa.analysis.StatementStore;
import it.unive.lisa.interprocedural.InterproceduralAnalysis;
import it.unive.lisa.lattices.ExpressionSet;
import it.unive.lisa.program.CompilationUnit;
import it.unive.lisa.program.Unit;
import it.unive.lisa.program.cfg.CFG;
import it.unive.lisa.program.cfg.CodeLocation;
import it.unive.lisa.program.cfg.statement.Expression;
import it.unive.lisa.program.cfg.statement.call.UnresolvedCall;
import it.unive.lisa.program.cfg.statement.evaluation.EvaluationOrder;
import it.unive.lisa.type.Type;

/**
 * A call to a function qualified by a type or a module (e.g.,
 * {@code Square::new(1)}). The function of a type can be a default one of a
 * trait the type implements (e.g., {@code Square::base()}, where {@code base}
 * is defined only in the trait): the call is then resolved in the trait. It can
 * also be a method, called as a function on its receiver (e.g.,
 * {@code Square::sides(&s)}, that is {@code s.sides()}).
 *
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 */
public class RustUnresolvedStaticCall extends UnresolvedCall {

	/**
	 * Builds the call.
	 *
	 * @param cfg        the cfg that this call belongs to
	 * @param location   the location where this call is defined
	 * @param qualifier  the type or the module qualifying the call
	 * @param targetName the name of the called function
	 * @param order      the evaluation order of the parameters
	 * @param staticType the static type of this call
	 * @param parameters the parameters of this call
	 */
	public RustUnresolvedStaticCall(CFG cfg, CodeLocation location, String qualifier, String targetName,
			EvaluationOrder order, Type staticType, Expression... parameters) {
		super(cfg, location, CallType.STATIC, qualifier, targetName, order, staticType, parameters);
	}

	@Override
	public <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> forwardSemanticsAux(
			InterproceduralAnalysis<A, D> interprocedural,
			AnalysisState<A> state,
			ExpressionSet[] params,
			StatementStore<A> expressions)
			throws SemanticException {
		UnresolvedCall call = definingCall();
		if (call == null)
			return super.forwardSemanticsAux(interprocedural, state, params, expressions);

		call.setSource(this);
		AnalysisState<A> result = call.forwardSemanticsAux(interprocedural, state, params, expressions);
		getMetaVariables().addAll(call.getMetaVariables());
		return result;
	}

	/**
	 * Yields the call to resolve in place of this one, or {@code null} if this
	 * one is resolved in the qualifying unit, that defines the called function.
	 * Otherwise, the function is either a default one of a trait implemented by
	 * the qualifying type, where the call is resolved, or a method called as a
	 * function (e.g., {@code Square::sides(&s)}, or {@code Shape::sides(&s)}):
	 * the call is then a method call on its first parameter (e.g.,
	 * {@code s.sides()}).
	 *
	 * @return the call to resolve in place of this one, or {@code null}
	 */
	private UnresolvedCall definingCall() {
		Unit unit = getProgram().getUnit(getQualifier());
		if (!(unit instanceof CompilationUnit) || !unit.getCodeMembersByName(getTargetName()).isEmpty())
			return null;

		CompilationUnit qualifier = (CompilationUnit) unit;
		for (CompilationUnit ancestor : qualifier.getImmediateAncestors())
			if (!ancestor.getCodeMembersByName(getTargetName()).isEmpty())
				return new UnresolvedCall(getCFG(), getLocation(), CallType.STATIC, ancestor.getName(),
						getTargetName(), getOrder(), getStaticType(), getParameters());

		if (getParameters().length > 0 && !qualifier.getInstanceCodeMembersByName(getTargetName(), true).isEmpty())
			return new UnresolvedCall(getCFG(), getLocation(), CallType.INSTANCE, "", getTargetName(), getOrder(),
					getStaticType(), getParameters());
		return null;
	}
}
