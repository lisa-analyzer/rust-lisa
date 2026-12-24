package it.unipr.frontend.visitor;

import static it.unipr.frontend.RustFrontendUtilities.locationOf;

import it.unipr.cfg.program.unit.RustEnumUnit;
import it.unipr.cfg.program.unit.RustTraitUnit;
import it.unipr.cfg.type.composite.RustArrayType;
import it.unipr.cfg.type.composite.RustForeignType;
import it.unipr.cfg.type.composite.RustReferenceType;
import it.unipr.cfg.type.composite.RustSliceType;
import it.unipr.cfg.type.composite.RustStructType;
import it.unipr.cfg.type.composite.RustTraitType;
import it.unipr.cfg.type.composite.RustTupleType;
import it.unipr.cfg.type.composite.enums.RustEnumSimpleVariant;
import it.unipr.cfg.type.composite.enums.RustEnumType;
import it.unipr.cfg.type.composite.enums.RustEnumVariant;
import it.unipr.cfg.type.numeric.floating.RustF32Type;
import it.unipr.cfg.type.numeric.floating.RustF64Type;
import it.unipr.cfg.type.numeric.integer.signed.RustI128Type;
import it.unipr.cfg.type.numeric.integer.signed.RustI16Type;
import it.unipr.cfg.type.numeric.integer.signed.RustI32Type;
import it.unipr.cfg.type.numeric.integer.signed.RustI64Type;
import it.unipr.cfg.type.numeric.integer.signed.RustI8Type;
import it.unipr.cfg.type.numeric.integer.signed.RustIsizeType;
import it.unipr.cfg.type.numeric.integer.unsigned.RustU128Type;
import it.unipr.cfg.type.numeric.integer.unsigned.RustU16Type;
import it.unipr.cfg.type.numeric.integer.unsigned.RustU32Type;
import it.unipr.cfg.type.numeric.integer.unsigned.RustU64Type;
import it.unipr.cfg.type.numeric.integer.unsigned.RustU8Type;
import it.unipr.cfg.type.numeric.integer.unsigned.RustUsizeType;
import it.unipr.cfg.type.primitive.RustBooleanType;
import it.unipr.cfg.type.primitive.RustCharType;
import it.unipr.cfg.type.primitive.RustPointerType;
import it.unipr.cfg.type.primitive.RustStrType;
import it.unipr.cfg.type.primitive.RustType;
import it.unipr.cfg.type.primitive.RustUnitType;
import it.unipr.frontend.RustFrontendUtilities;
import it.unipr.frontend.RustModule;
import it.unipr.rust.antlr.RustBaseVisitor;
import it.unipr.rust.antlr.RustParser.BoundContext;
import it.unipr.rust.antlr.RustParser.Enum_field_declContext;
import it.unipr.rust.antlr.RustParser.Enum_field_decl_listContext;
import it.unipr.rust.antlr.RustParser.Enum_tuple_fieldContext;
import it.unipr.rust.antlr.RustParser.Enum_tuple_field_listContext;
import it.unipr.rust.antlr.RustParser.Enum_variantContext;
import it.unipr.rust.antlr.RustParser.Enum_variant_listContext;
import it.unipr.rust.antlr.RustParser.Enum_variant_mainContext;
import it.unipr.rust.antlr.RustParser.ExprContext;
import it.unipr.rust.antlr.RustParser.Field_declContext;
import it.unipr.rust.antlr.RustParser.Field_decl_listContext;
import it.unipr.rust.antlr.RustParser.Fn_rtypeContext;
import it.unipr.rust.antlr.RustParser.IdentContext;
import it.unipr.rust.antlr.RustParser.Impl_whatContext;
import it.unipr.rust.antlr.RustParser.Prim_boundContext;
import it.unipr.rust.antlr.RustParser.RtypeContext;
import it.unipr.rust.antlr.RustParser.Struct_tailContext;
import it.unipr.rust.antlr.RustParser.TyContext;
import it.unipr.rust.antlr.RustParser.Ty_pathContext;
import it.unipr.rust.antlr.RustParser.Ty_path_mainContext;
import it.unipr.rust.antlr.RustParser.Ty_path_parentContext;
import it.unipr.rust.antlr.RustParser.Ty_path_segment_no_superContext;
import it.unipr.rust.antlr.RustParser.Ty_path_tailContext;
import it.unipr.rust.antlr.RustParser.Ty_sumContext;
import it.unipr.rust.antlr.RustParser.Ty_sum_listContext;
import it.unive.lisa.program.ClassUnit;
import it.unive.lisa.program.Global;
import it.unive.lisa.program.Program;
import it.unive.lisa.program.Unit;
import it.unive.lisa.type.Type;
import it.unive.lisa.type.Untyped;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import org.apache.commons.lang3.tuple.Pair;

/**
 * Type visitor for Rust, managing the parsing of Rust types.
 * 
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustTypeVisitor extends RustBaseVisitor<Object> {

	private final RustModule module;
	private final String filePath;
	private final Unit unit;
	private final Program program;

	/**
	 * Constructs a {@link RustTypeVisitor} instance.
	 * 
	 * @param module the module where the types are written, resolving their
	 *                   names
	 * @param unit   the unit of reference (e.g., the struct of an impl block,
	 *                   for {@code Self})
	 */
	public RustTypeVisitor(RustModule module, Unit unit) {
		this.module = module;
		this.filePath = module.getFilePath();
		this.unit = unit;
		this.program = module.getProgram();
	}

	@Override
	public Type visitTy(TyContext ctx) {
		if (ctx.ty_path() != null) {
			// TODO Skipping macro_tail? part
			return visitTy_path(ctx.ty_path());
		}

		boolean mutable = false;

		switch (ctx.getChild(0).getText()) {
		case "_":
			return Untyped.INSTANCE;
		case "(":
			if (ctx.ty_sum() != null) {

				Type type = visitTy_sum(ctx.ty_sum());

				if (ctx.ty_sum_list() != null) {
					List<Type> remainingTypes = visitTy_sum_list(ctx.ty_sum_list());
					remainingTypes.add(0, type);

					RustTupleType tuple = new RustTupleType(remainingTypes);
					return RustTupleType.lookup(tuple);
				}

				return type;
			}

			return RustUnitType.getInstance();

		case "[":
			Type arrayType = visitTy_sum(ctx.ty_sum());

			if (ctx.expr() != null) { // array declaration
				RustArrayType array = new RustArrayType(arrayType, getConstantValue(ctx.expr()));
				return RustArrayType.lookup(array);
			}

		case "&":
			// TODO Ignoring lifetimes for now
			if (ctx.getChild(1) != null && ctx.getChild(1).getText().equals("mut"))
				mutable = true;

			// slice type
			if (ctx.ty().ty_sum() != null && ctx.ty().getChild(0).getText().equals("[")) {
				Type innerType = visitTy_sum(ctx.ty().ty_sum());
				return new RustSliceType(innerType, mutable);
			}

			return new RustReferenceType(visitTy(ctx.ty()), mutable);

		case "&&":
			// TODO Ignoring lifetimes for now
			if (ctx.getChild(1).getText().equals("mut"))
				mutable = true;

			return new RustReferenceType(new RustReferenceType(visitTy(ctx.ty()), mutable), false);

		case "*":
			if (ctx.mut_or_const().getText().equals("mut"))
				mutable = true;

			RustPointerType pointer = new RustPointerType(visitTy(ctx.ty()), mutable);
			return RustPointerType.lookup(pointer);

		case "dyn":
			return traitObject(ctx.bound());

		default:
			// a function pointer type (e.g., fn(i32) -> i32), whose values
			// (the functions) are not modeled: any type, as the types outside
			// the crate
			return Untyped.INSTANCE;
		}
	}

	/**
	 * Yields the type of a trait object with the given bounds (e.g.,
	 * {@code dyn Shape} or {@code dyn Shape + Send}), that is the one of the
	 * trait written with no {@code dyn} (e.g., {@code Shape} in {@code &Shape},
	 * in Rust 2015): the trait of the crate among the bounds, standing for any
	 * type implementing it, as the other ones are auto traits (e.g.,
	 * {@code Send}) or lifetimes, or any type if there is none (e.g.,
	 * {@code dyn Fn(i32) -> i32} or {@code dyn std::error::Error}).
	 */
	private Type traitObject(BoundContext bound) {
		for (BoundContext b = bound; b != null; b = b.bound()) {
			Prim_boundContext prim = b.prim_bound();
			if (prim.ty_path() != null) {
				Type type = visitTy_path(prim.ty_path());
				if (type instanceof RustTraitType)
					return type;
			}
		}
		return Untyped.INSTANCE;
	}

	private Integer getConstantValue(ExprContext expr) {
		// TODO We are just parsing the integer literals, the rest for now is
		// out of our scope
		try {
			return RustFrontendUtilities.integerValue(expr.getText()).intValue();
		} catch (NumberFormatException nfe) {
			return null;
		}
	}

	@Override
	public Type visitTy_path(Ty_pathContext ctx) {
		// TODO: we skip for the moment for_lifetime?
		return visitTy_path_main(ctx.ty_path_main());
	}

	@Override
	public Type visitTy_path_main(Ty_path_mainContext ctx) {
		Ty_path_segment_no_superContext tail = ctx.ty_path_tail().ty_path_segment_no_super();
		if (ctx.getChildCount() > 1 && tail != null && tail.ident() != null) {
			// a type of a module, e.g., geometry::Point
			List<String> segments = ctx.ty_path_parent() == null ? new ArrayList<>(List.of("crate"))
					: segments(ctx.ty_path_parent());
			if (segments == null)
				// a path through a qualified type (e.g., <T as Shape>::Item),
				// that denotes an associated type: any type, as for Self::Item
				// (it is not resolved by its last name, that may be the one of
				// a type of the crate)
				return Untyped.INSTANCE;
			segments.add(tail.ident().getText());
			String name = module.resolveType(segments);
			// a path denoting no type of the crate denotes a type outside it
			// (e.g., std::collections::HashMap), or an associated type (e.g.,
			// Self::Item): it is not resolved by its last name, that may be
			// the one of a type of the crate
			return name == null ? Untyped.INSTANCE : named(name);
		}

		// TODO: we are currently handling just the production ty_path_tail
		return visitTy_path_tail(ctx.ty_path_tail());
	}

	/**
	 * Yields the segments of a path to a module or a type, or {@code null} if
	 * the path is not made of names (e.g., {@code <T as Trait>}).
	 */
	private static List<String> segments(Ty_path_parentContext ctx) {
		List<String> segments = new ArrayList<>();
		if (ctx.ty_path_parent() != null) {
			segments = segments(ctx.ty_path_parent());
			if (segments == null)
				return null;
		} else if (ctx.getChild(0).getText().equals("::"))
			// a path from the crate root (in Rust 2015)
			segments.add("crate");

		if (ctx.ty_path_segment() != null) {
			Ty_path_segment_no_superContext segment = ctx.ty_path_segment().ty_path_segment_no_super();
			segments.add(segment == null ? "super" : segment.ident() == null ? "Self" : segment.ident().getText());
		} else if (ctx.getChild(0).getText().equals("self") || ctx.getChild(0).getText().equals("crate"))
			segments.add(ctx.getChild(0).getText());
		else
			return null;
		return segments;
	}

	/**
	 * Yields the struct, trait, enum or foreign type with the given (full)
	 * name, or {@code null} if there is none.
	 */
	private static RustType named(String name) {
		if (RustStructType.has(name))
			return RustStructType.get(name);
		else if (RustTraitType.has(name))
			return RustTraitType.get(name);
		else if (RustEnumType.has(name))
			return RustEnumType.get(name);
		else if (RustForeignType.has(name))
			return RustForeignType.get(name);
		return null;
	}

	@Override
	public Type visitTy_path_tail(Ty_path_tailContext ctx) {
		if (ctx.ty_path_segment_no_super() == null)
			// a trait of closures and functions (e.g., Fn(i32) -> i32 in
			// &Fn(i32) -> i32), whose values are not modeled: any type
			return Untyped.INSTANCE;
		return visitTy_path_segment_no_super(ctx.ty_path_segment_no_super());
	}

	@Override
	public Type visitTy_path_segment_no_super(Ty_path_segment_no_superContext ctx) {
		// TODO skipping ty_args?
		return ctx.ident() == null ? selfType() : visitIdent(ctx.ident());
	}

	/**
	 * Yields the type denoted by {@code Self}, that is, the type of the unit
	 * where it occurs: the struct, enum or primitive type (e.g., {@code i32} in
	 * {@code impl Double for i32}) of an {@code impl} block, or the trait
	 * (standing for any type implementing it).
	 *
	 * @return the type denoted by {@code Self}
	 *
	 * @throws IllegalAccessError if {@code Self} occurs outside of an
	 *                                {@code impl} block or a trait
	 */
	public RustType selfType() {
		String name = unit.getName();
		if (unit instanceof RustTraitUnit)
			return RustTraitType.get(name);
		else if (unit instanceof RustEnumUnit)
			return RustEnumType.get(name);
		else if (RustStructType.has(name))
			return RustStructType.get(name);
		else if (primitiveType(name) != null)
			return (RustType) primitiveType(name);
		throw new IllegalAccessError("Unable to find \"Self\" type");
	}

	/**
	 * Yields the primitive type with the given name (e.g., {@code i32}), if
	 * any.
	 * 
	 * @param name the name
	 * 
	 * @return the primitive type named {@code name}, or {@code null} if there
	 *             is none
	 */
	public static Type primitiveType(String name) {
		switch (name) {
		case "f32":
			return RustF32Type.getInstance();
		case "f64":
			return RustF64Type.getInstance();
		case "i8":
			return RustI8Type.getInstance();
		case "i16":
			return RustI16Type.getInstance();
		case "i32":
			return RustI32Type.getInstance();
		case "i64":
			return RustI64Type.getInstance();
		case "i128":
			return RustI128Type.getInstance();
		case "isize":
			return RustIsizeType.getInstance();
		case "u8":
			return RustU8Type.getInstance();
		case "u16":
			return RustU16Type.getInstance();
		case "u32":
			return RustU32Type.getInstance();
		case "u64":
			return RustU64Type.getInstance();
		case "u128":
			return RustU128Type.getInstance();
		case "usize":
			return RustUsizeType.getInstance();
		case "bool":
			return RustBooleanType.getInstance();
		case "str":
			return RustStrType.getInstance();
		case "char":
			return RustCharType.getInstance();
		default:
			return null;
		}
	}

	@Override
	public Type visitIdent(IdentContext ctx) {
		// TODO skipping "auto", "default" and "union"
		Type primitive = primitiveType(ctx.Ident().getText());
		if (primitive != null)
			return primitive;

		// a type declared in (or imported by) the module, or in the crate root
		String name = module.resolveType(List.of(ctx.Ident().getText()));
		if (name != null)
			return named(name);
		if (RustForeignType.has(ctx.Ident().getText()))
			// a type declared in an extern block
			return RustForeignType.get(ctx.Ident().getText());
		// else, a type outside the crate (e.g., Vec, String or Option, whose
		// values are not modeled), or a type parameter (e.g., T in
		// fn id<T>(x: T) -> T): any type
		return Untyped.INSTANCE;
	}

	@Override
	public Type visitTy_sum(Ty_sumContext ctx) {
		// TODO skipping ('+' bound)? grammar branch
		return visitTy(ctx.ty());
	}

	@Override
	public List<Type> visitTy_sum_list(Ty_sum_listContext ctx) {
		List<Type> types = new LinkedList<>();
		for (Ty_sumContext tyCtx : ctx.ty_sum()) {
			types.add(visitTy_sum(tyCtx));
		}
		return types;
	}

	@Override
	public Type visitRtype(RtypeContext ctx) {
		// Skipping '!' part
		if (ctx.ty() != null)
			return visitTy(ctx.ty());

		return null;
	}

	@Override
	public Type visitFn_rtype(Fn_rtypeContext ctx) {
		// TODO Ignoring "!" types
		if (ctx.ty() != null)
			return visitTy(ctx.ty());
		if (ctx.bound() != null)
			// a type implementing a trait (e.g., impl Shape), as a type
			// parameter: any type
			return Untyped.INSTANCE;

		return RustUnitType.getInstance();
	}

	@Override
	public List<Global> visitStruct_tail(Struct_tailContext ctx) {
		// TODO skipping first and second
		if (ctx.field_decl_list() != null)
			return visitField_decl_list(ctx.field_decl_list());

		// This is a struct with no declaration of types inside
		return new ArrayList<Global>();
	}

	@Override
	public Global visitField_decl(Field_declContext ctx) {
		// TODO skipping attr* and visibility?
		String name = ctx.ident().getText();
		Type type = visitTy_sum(ctx.ty_sum());

		return new Global(RustFrontendUtilities.locationOf(ctx, filePath), unit, name, true, type);
	}

	@Override
	public List<Global> visitField_decl_list(Field_decl_listContext ctx) {
		List<Global> declarations = new ArrayList<>();
		for (Field_declContext fdCtx : ctx.field_decl())
			declarations.add(visitField_decl(fdCtx));

		return declarations;
	}

	@Override
	public Pair<Type, Type> visitImpl_what(Impl_whatContext ctx) {
		// TODO These are the remaining rules to parse
		// impl_what
		// : '!' ty_sum 'for' ty_sum
		// | ty_sum 'for' '..'
		// ;

		if (ctx.ty_sum().size() == 2 && !ctx.children.get(0).getText().equals("!")) {
			// impl that implements trait
			Type struct = visitTy_sum(ctx.ty_sum(1));
			Type trait = visitTy_sum(ctx.ty_sum(0));

			return Pair.of(struct, trait);

		} else if (ctx.ty_sum().size() == 1) {
			// impl for a struct
			return Pair.of(visitTy_sum(ctx.ty_sum(0)), null);
		} else
			return null;
	}

	@Override
	public RustEnumVariant visitEnum_variant(Enum_variantContext ctx) {
		// TODO skipping attr*
		return visitEnum_variant_main(ctx.enum_variant_main());
	}

	@Override
	public List<RustEnumVariant> visitEnum_variant_list(Enum_variant_listContext ctx) {
		List<RustEnumVariant> variants = new ArrayList<>();
		for (Enum_variantContext variantCtx : ctx.enum_variant())
			variants.add(visitEnum_variant(variantCtx));

		return variants;
	}

	@Override
	public RustEnumVariant visitEnum_variant_main(Enum_variant_mainContext ctx) {
		String name = ctx.ident().getText();

		if (ctx.expr() != null) {
			// TODO This is a custom discriminant for a fieldless enumeration.
			// This could be cast to an integer later on. This is too coarse for
			// now.
			// Please see
			// "https://doc.rust-lang.org/reference/items/enumerations.html#custom-discriminant-values-for-fieldless-enumerations"
		} else if (ctx.children.size() > 1 && ctx.children.get(1).getText().equals("(")) {
			if (ctx.enum_tuple_field_list() != null) {
				List<Type> tupleFieldList = visitEnum_tuple_field_list(ctx.enum_tuple_field_list());
				RustTupleType tuple = new RustTupleType(tupleFieldList);
				RustTupleType.lookup(tuple);

				return tuple;
			}
		} else if (ctx.children.size() > 1 && ctx.children.get(1).getText().equals("{")) {
			if (ctx.enum_field_decl_list() != null) {
				List<Global> fieldList = visitEnum_field_decl_list(ctx.enum_field_decl_list());

				ClassUnit structUnit = new ClassUnit(locationOf(ctx, filePath), program,
						unit.toString() + "::" + name, true);
				RustStructType struct = RustStructType.lookup(name, structUnit);

				for (Global f : fieldList)
					structUnit.addInstanceGlobal(f);

				return struct;
			}
		}

		return new RustEnumSimpleVariant(name);
	}

	@Override
	public Type visitEnum_tuple_field(Enum_tuple_fieldContext ctx) {
		return visitTy_sum(ctx.ty_sum());
	}

	@Override
	public List<Type> visitEnum_tuple_field_list(Enum_tuple_field_listContext ctx) {
		List<Type> types = new ArrayList<>();
		for (Enum_tuple_fieldContext typeCtx : ctx.enum_tuple_field())
			types.add(visitEnum_tuple_field(typeCtx));

		return types;
	}

	@Override
	public Global visitEnum_field_decl(Enum_field_declContext ctx) {
		String name = ctx.ident().getText();
		Type type = visitTy_sum(ctx.ty_sum());

		return new Global(RustFrontendUtilities.locationOf(ctx, filePath), unit, name, true, type);
	}

	@Override
	public List<Global> visitEnum_field_decl_list(Enum_field_decl_listContext ctx) {
		List<Global> globals = new ArrayList<>();
		for (Enum_field_declContext typeCtx : ctx.enum_field_decl())
			globals.add(visitEnum_field_decl(typeCtx));

		return globals;
	}

}
