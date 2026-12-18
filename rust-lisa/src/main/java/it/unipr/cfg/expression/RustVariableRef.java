package it.unipr.cfg.expression;

import it.unipr.cfg.expression.binary.RustAccessMemberExpression;
import it.unipr.cfg.program.cfg.RustCFG;
import it.unive.lisa.analysis.AbstractDomain;
import it.unive.lisa.analysis.AbstractLattice;
import it.unive.lisa.analysis.AnalysisState;
import it.unive.lisa.analysis.SemanticException;
import it.unive.lisa.analysis.StatementStore;
import it.unive.lisa.interprocedural.InterproceduralAnalysis;
import it.unive.lisa.lattices.heap.allocations.AllocationSite;
import it.unive.lisa.lattices.heap.allocations.HeapAllocationSite;
import it.unive.lisa.program.cfg.CFG;
import it.unive.lisa.program.cfg.CodeLocation;
import it.unive.lisa.program.cfg.statement.VariableRef;
import it.unive.lisa.type.Type;
import it.unive.lisa.type.Untyped;

/**
 * A Rust reference to a variable of the current CFG, identified by its name.
 * 
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustVariableRef extends VariableRef {

	private final String name;
	private final boolean mutable;

	/**
	 * Builds the untyped variable reference, identified by its name. The type
	 * of this variable reference is {@link Untyped#INSTANCE}.
	 * 
	 * @param cfg      the cfg that this expression belongs to
	 * @param location the location of this variable reference
	 * @param name     the name of this variable reference
	 * @param mutable  the mutability of this variable reference
	 */
	public RustVariableRef(CFG cfg, CodeLocation location, String name, boolean mutable) {
		this(cfg, location, name, mutable, Untyped.INSTANCE);
	}

	/**
	 * Builds the variable reference, identified by its name, happening at the
	 * given location in the program.
	 * 
	 * @param cfg      the cfg that this expression belongs to
	 * @param location the location where the expression is defined within the
	 *                     program
	 * @param name     the name of this variable
	 * @param mutable  the mutability of this variable reference
	 * @param type     the type of this variable
	 */
	public RustVariableRef(CFG cfg, CodeLocation location, String name, boolean mutable, Type type) {
		super(cfg, location, name, type);
		this.name = name;
		this.mutable = mutable;
	}

	@Override
	public int hashCode() {
		final int prime = 31;
		int result = super.hashCode();
		result = prime * result + ((name == null) ? 0 : name.hashCode()) + ((mutable ? 1 : 0));
		return result;
	}

	@Override
	public boolean equals(Object obj) {
		if (this == obj)
			return true;

		if (!super.equals(obj))
			return false;

		if (getClass() != obj.getClass())
			return false;

		RustVariableRef other = (RustVariableRef) obj;

		if (name == null) {
			if (other.name != null)
				return false;
		} else if (!name.equals(other.name))
			return false;

		if (other.mutable != this.mutable)
			return false;

		return true;
	}

	/**
	 * Yields true if this variable is mutable.
	 * 
	 * @return true if this variable is mutable
	 */
	public boolean isMutable() {
		return mutable;
	}

	/**
	 * Yields the memory cell storing a local variable whose address is taken
	 * (see {@link RustCFG#isBorrowed(String)}). There is one cell for each
	 * variable name of each cfg, and cells are strong: Rust forbids references
	 * to a local variable that outlive it.
	 * 
	 * @param cfg      the cfg the variable belongs to
	 * @param name     the name of the variable
	 * @param type     the static type of the variable
	 * @param location the location where the cell is accessed
	 * 
	 * @return the memory cell of the variable
	 */
	public static AllocationSite cellOf(CFG cfg, String name, Type type, CodeLocation location) {
		// a heap allocation site, as LiSA's heap domains copy stack
		// allocation sites when they are assigned (value semantics), while
		// references to the cell must be aliases
		return new HeapAllocationSite(type, cfg.getDescriptor().getFullName() + "::" + name, false, location);
	}

	/**
	 * Yields whether the address of the referenced variable is taken in its
	 * cfg, that is, whether the variable is stored in a memory cell. The name
	 * of a field (e.g., {@code q} in {@code p.q}) is not a variable, even if a
	 * variable with the same name is borrowed.
	 * 
	 * @return {@code true} if the variable is stored in a memory cell
	 */
	public boolean isBorrowed() {
		if (getParentStatement() instanceof RustAccessMemberExpression
				&& ((RustAccessMemberExpression) getParentStatement()).getRight() == this)
			return false;
		return getCFG() instanceof RustCFG && ((RustCFG) getCFG()).isBorrowed(getName());
	}

	@Override
	public <A extends AbstractLattice<A>, D extends AbstractDomain<A>> AnalysisState<A> forwardSemantics(
			AnalysisState<A> entryState,
			InterproceduralAnalysis<A, D> interprocedural,
			StatementStore<A> expressions)
			throws SemanticException {
		if (!isBorrowed())
			return super.forwardSemantics(entryState, interprocedural, expressions);
		AllocationSite cell = cellOf(getCFG(), getName(), getStaticType(), getLocation());
		return interprocedural.getAnalysis().smallStepSemantics(entryState, cell, this);
	}

	@Override
	public String toString() {
		return (mutable ? "mut " : "") + name;
	}

}
