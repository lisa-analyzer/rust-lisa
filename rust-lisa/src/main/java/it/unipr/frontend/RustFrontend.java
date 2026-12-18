package it.unipr.frontend;

import static it.unipr.frontend.RustFrontendUtilities.locationOf;

import it.unipr.cfg.program.unit.RustEnumUnit;
import it.unipr.cfg.program.unit.RustTraitUnit;
import it.unipr.cfg.type.composite.RustArrayType;
import it.unipr.cfg.type.composite.RustForeignType;
import it.unipr.cfg.type.composite.RustStructType;
import it.unipr.cfg.type.composite.RustTraitType;
import it.unipr.cfg.type.composite.RustTupleType;
import it.unipr.cfg.type.composite.enums.RustEnumType;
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
import it.unipr.cfg.type.primitive.RustUnitType;
import it.unipr.frontend.visitor.RustCodeMemberVisitor;
import it.unipr.frontend.visitor.RustTypeVisitor;
import it.unipr.rust.antlr.RustBaseVisitor;
import it.unipr.rust.antlr.RustLexer;
import it.unipr.rust.antlr.RustParser;
import it.unipr.rust.antlr.RustParser.Any_identContext;
import it.unipr.rust.antlr.RustParser.Enum_declContext;
import it.unipr.rust.antlr.RustParser.Enum_variantContext;
import it.unipr.rust.antlr.RustParser.ExprContext;
import it.unipr.rust.antlr.RustParser.Extern_modContext;
import it.unipr.rust.antlr.RustParser.Foreign_itemContext;
import it.unipr.rust.antlr.RustParser.IdentContext;
import it.unipr.rust.antlr.RustParser.ItemContext;
import it.unipr.rust.antlr.RustParser.Mod_bodyContext;
import it.unipr.rust.antlr.RustParser.Pub_itemContext;
import it.unipr.rust.antlr.RustParser.Struct_declContext;
import it.unipr.rust.antlr.RustParser.Trait_declContext;
import it.unipr.rust.antlr.RustParser.Trait_itemContext;
import it.unipr.rust.antlr.RustParser.Ty_sumContext;
import it.unipr.rust.antlr.RustParser.Use_itemContext;
import it.unipr.rust.antlr.RustParser.Use_item_listContext;
import it.unipr.rust.antlr.RustParser.Use_pathContext;
import it.unipr.rust.antlr.RustParser.Use_suffixContext;
import it.unive.lisa.program.AbstractClassUnit;
import it.unive.lisa.program.ClassUnit;
import it.unive.lisa.program.CompilationUnit;
import it.unive.lisa.program.ConstantGlobal;
import it.unive.lisa.program.Global;
import it.unive.lisa.program.Program;
import it.unive.lisa.program.SourceCodeLocation;
import it.unive.lisa.program.Unit;
import it.unive.lisa.program.cfg.AbstractCodeMember;
import it.unive.lisa.program.cfg.CFG;
import it.unive.lisa.program.cfg.CodeLocation;
import it.unive.lisa.program.cfg.CodeMember;
import it.unive.lisa.program.cfg.edge.SequentialEdge;
import it.unive.lisa.program.cfg.statement.Statement;
import it.unive.lisa.program.cfg.statement.call.Call.CallType;
import it.unive.lisa.program.cfg.statement.call.UnresolvedCall;
import it.unive.lisa.program.cfg.statement.evaluation.EvaluationOrder;
import it.unive.lisa.program.cfg.statement.evaluation.LeftToRightEvaluation;
import it.unive.lisa.symbolic.value.Constant;
import it.unive.lisa.type.Type;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.ParserRuleContext;
import org.apache.commons.lang3.tuple.Pair;

/**
 * The Rust front-end for LiSA.
 * 
 * @author <a href="mailto:vincenzo.arceri@unipr.it">Vincenzo Arceri</a>
 * @author <a href="mailto:simone.gazza@studenti.unipr.it">Simone Gazza</a>
 */
public class RustFrontend extends RustBaseVisitor<Object> {

	/**
	 * The parameter evaluation order strategy.
	 */
	public static final EvaluationOrder EVALUATION_ORDER = LeftToRightEvaluation.INSTANCE;

	/**
	 * File path of the Rust program to be analyzed
	 */
	private final String filePath;

	/**
	 * LiSA program corresponding to the Rust program located at
	 * {@code filePath}
	 */
	private final Program program;

	/**
	 * The module whose items are being visited
	 */
	private RustModule module;

	private RustFrontend(String filePath) {
		this.filePath = filePath;
		this.program = new Program(new RustFeatures(), new RustTypeSystem());
	}

	private void registerTypes() {
		program.getTypes().registerType(RustF32Type.getInstance());
		program.getTypes().registerType(RustF64Type.getInstance());
		program.getTypes().registerType(RustI8Type.getInstance());
		program.getTypes().registerType(RustI16Type.getInstance());
		program.getTypes().registerType(RustI32Type.getInstance());
		program.getTypes().registerType(RustI64Type.getInstance());
		program.getTypes().registerType(RustI128Type.getInstance());
		program.getTypes().registerType(RustIsizeType.getInstance());
		program.getTypes().registerType(RustU8Type.getInstance());
		program.getTypes().registerType(RustU16Type.getInstance());
		program.getTypes().registerType(RustU32Type.getInstance());
		program.getTypes().registerType(RustU64Type.getInstance());
		program.getTypes().registerType(RustU128Type.getInstance());
		program.getTypes().registerType(RustUsizeType.getInstance());
		program.getTypes().registerType(RustBooleanType.getInstance());
		program.getTypes().registerType(RustCharType.getInstance());
		program.getTypes().registerType(RustStrType.getInstance());
		program.getTypes().registerType(RustUnitType.getInstance());
		RustPointerType.all().forEach(program.getTypes()::registerType);
		RustStructType.all().forEach(program.getTypes()::registerType);
		RustEnumType.all().forEach(program.getTypes()::registerType);
		RustArrayType.all().forEach(program.getTypes()::registerType);
		RustTupleType.all().forEach(program.getTypes()::registerType);
		RustTraitType.all().forEach(program.getTypes()::registerType);
		RustForeignType.all().forEach(program.getTypes()::registerType);
	}

	/**
	 * Yields the {@link Program} corresponding to the Rust program located at
	 * {@code filePath}.
	 * 
	 * @param filePath the file path where the Rust program to be analyzed
	 * 
	 * @return the {@link Program} corresponding to the Rust program located at
	 *             {@code filePath}
	 * 
	 * @throws IOException if anything goes wrong during reading the file
	 */
	public static Program processFile(String filePath) throws IOException {
		return new RustFrontend(filePath).toLiSAProgram();
	}

	/**
	 * Yields the {@link Program} corresponding to the Rust program located at
	 * {@code filePath}.
	 * 
	 * @return the {@link Program} corresponding to the Rust program located at
	 *             {@code filePath}
	 * 
	 * @throws IOException if anything goes wrong during reading the file
	 */
	private Program toLiSAProgram() throws IOException {
		ClassUnit mainUnit = new ClassUnit(new SourceCodeLocation(filePath, 0, 0), program, filePath, false);
		program.addUnit(mainUnit);
		RustModule root = new RustModule(mainUnit, filePath, new File(filePath).getParent(), parse(filePath));

		// the modules and the items they declare are known before visiting
		// the items, so that an item can refer to one declared after it
		// (e.g., a trait method returning a struct, or a call to a function
		// of a module declared later)
		declare(root);
		declareGlobals(root);
		visitModule(root);

		// the constants and the statics are set before running the program
		if (initializer(root) != null)
			for (CFG main : program.getEntryPoints())
				callInitializer(main, root);

		registerTypes();
		return program;
	}

	private static Mod_bodyContext parse(String file) throws IOException {
		try (InputStream is = new FileInputStream(file)) {
			RustLexer lexer = new RustLexer(CharStreams.fromStream(is, StandardCharsets.UTF_8));
			RustParser parser = new RustParser(new CommonTokenStream(lexer));
			return parser.crate().mod_body();
		}
	}

	/**
	 * Declares the items of the given module, and of the modules declared in
	 * it: the modules, creating their units and parsing their files; the
	 * structs, enums and traits, creating their units; the functions; and the
	 * {@code use} declarations. The fields, variants and code of the items are
	 * added when visiting them.
	 * 
	 * @param module the module
	 * 
	 * @throws IOException if the file of a module cannot be read
	 */
	private void declare(RustModule module) throws IOException {
		String file = module.getFilePath();
		for (ItemContext i : module.getBody().item()) {
			Pub_itemContext ctx = i.pub_item();
			if (ctx == null)
				continue;

			if (ctx.struct_decl() != null) {
				String name = module.declareType(ctx.struct_decl().ident().getText());
				RustStructType.lookup(name, new ClassUnit(locationOf(ctx.struct_decl(), file), program, name, true));
			} else if (ctx.enum_decl() != null) {
				String name = module.declareType(ctx.enum_decl().ident().getText());
				RustEnumType.lookup(name, new RustEnumUnit(locationOf(ctx.enum_decl(), file), program, name, true));
			} else if (ctx.trait_decl() != null) {
				Trait_declContext trait = ctx.trait_decl();
				String name = module.declareType(trait.ident().getText());
				RustTraitUnit unit = new RustTraitUnit(locationOf(trait, file), program, name,
						trait.getChild(0).getText().equals("unsafe"));
				RustTraitType.lookup(name, unit);
				// the default methods of the trait are code of the program
				program.addUnit(unit);
			} else if (ctx.fn_decl() != null)
				module.declareFunction(ctx.fn_decl().fn_head().ident().getText());
			else if (ctx.use_decl() != null)
				declareUse(module, ctx.use_decl().use_path());
			else if (ctx.mod_decl() != null)
				declare(module.declareModule(ctx.mod_decl().ident().getText(), locationOf(ctx.mod_decl(), file),
						file, ctx.mod_decl().mod_body()));
			else if (ctx.mod_decl_short() != null) {
				String name = ctx.mod_decl_short().ident().getText();
				String moduleFile = moduleFile(module, name);
				declare(module.declareModule(name, locationOf(ctx.mod_decl_short(), file), moduleFile,
						parse(moduleFile)));
			}
		}
	}

	/**
	 * Declares the constants and the statics of the given module, and of the
	 * modules declared in it, as globals of their units, once all the types are
	 * known (e.g., {@code static LIMIT: Bound} before {@code Bound}). A
	 * constant, or a static that is not mutable, initialized by a literal
	 * (e.g., {@code const MAX: i32 = 10;}) is read as its value, any other one
	 * (e.g., a struct, or a mutable static) is set by the initializer of the
	 * module (see {@link #initializer(RustModule)}).
	 * 
	 * @param module the module
	 */
	private void declareGlobals(RustModule module) {
		for (ItemContext i : module.getBody().item()) {
			Pub_itemContext ctx = i.pub_item();
			if (ctx == null)
				continue;

			if (ctx.const_decl() != null)
				declareGlobal(module, ctx.const_decl(), ctx.const_decl().ident(), ctx.const_decl().ty_sum(),
						ctx.const_decl().expr(), false);
			else if (ctx.static_decl() != null)
				declareGlobal(module, ctx.static_decl(), ctx.static_decl().ident(), ctx.static_decl().ty_sum(),
						ctx.static_decl().expr(), ctx.static_decl().getChild(1).getText().equals("mut"));
			else if (ctx.mod_decl() != null)
				declareGlobals(module.getModule(ctx.mod_decl().ident().getText()));
			else if (ctx.mod_decl_short() != null)
				declareGlobals(module.getModule(ctx.mod_decl_short().ident().getText()));
		}
	}

	private void declareGlobal(RustModule module, ParserRuleContext ctx, IdentContext name, Ty_sumContext ty,
			ExprContext init, boolean mutable) {
		Type type = new RustTypeVisitor(module, module.getUnit()).visitTy_sum(ty);
		CodeLocation location = locationOf(ctx, module.getFilePath());
		Object value = RustFrontendUtilities.constantValue(init);
		Global global;
		if (!mutable && !type.isInMemoryType() && (value instanceof Number || value instanceof Boolean))
			global = new ConstantGlobal(location, module.getUnit(), name.getText(),
					new Constant(type, value, locationOf(init, module.getFilePath())));
		else
			global = new Global(location, module.getUnit(), name.getText(), false, type);
		module.getUnit().addGlobal(global);
		module.declareGlobal(global);
	}

	/**
	 * Adds the initializer of the given module, and of the modules declared in
	 * it, setting their constants and statics that are not read as their values
	 * (see {@link #declareGlobals(RustModule)}): it calls the initializers of
	 * the modules declared in the module, then initializes its constants and
	 * statics (see
	 * {@link RustCodeMemberVisitor#visitInitializer(CodeLocation, List, List)}).
	 * 
	 * @param module the module
	 * 
	 * @return the initializer, or {@code null} if there is nothing to
	 *             initialize
	 */
	private CFG initializer(RustModule module) {
		String file = module.getFilePath();
		List<Pair<CodeLocation, Unit>> modules = new ArrayList<>();
		List<Pair<ParserRuleContext, Global>> globals = new ArrayList<>();
		for (ItemContext i : module.getBody().item()) {
			Pub_itemContext ctx = i.pub_item();
			if (ctx == null)
				continue;

			ParserRuleContext declaration = null;
			String name = null;
			if (ctx.const_decl() != null) {
				declaration = ctx.const_decl();
				name = ctx.const_decl().ident().getText();
			} else if (ctx.static_decl() != null) {
				declaration = ctx.static_decl();
				name = ctx.static_decl().ident().getText();
			} else if (ctx.mod_decl() != null || ctx.mod_decl_short() != null) {
				ParserRuleContext mod = ctx.mod_decl() != null ? ctx.mod_decl() : ctx.mod_decl_short();
				RustModule declared = module.getModule(ctx.mod_decl() != null ? ctx.mod_decl().ident().getText()
						: ctx.mod_decl_short().ident().getText());
				if (initializer(declared) != null)
					modules.add(Pair.of(locationOf(mod, file), declared.getUnit()));
			}

			Global global = name == null ? null : module.getUnit().getGlobal(name);
			if (global != null && !(global instanceof ConstantGlobal))
				globals.add(Pair.of(declaration, global));
		}

		if (modules.isEmpty() && globals.isEmpty())
			return null;

		CFG initializer = new RustCodeMemberVisitor(module, module.getUnit())
				.visitInitializer(locationOf(module.getBody(), file), modules, globals);
		module.getUnit().addCodeMember(initializer);
		return initializer;
	}

	/**
	 * Calls the initializer of the given (root) module at the start of the
	 * given entry point (i.e., {@code main}).
	 * 
	 * @param main the entry point
	 * @param root the root module
	 */
	private static void callInitializer(CFG main, RustModule root) {
		Statement entry = main.getEntrypoints().iterator().next();
		UnresolvedCall call = new UnresolvedCall(main, main.getDescriptor().getLocation(), CallType.STATIC,
				root.getUnit().getName(), RustCodeMemberVisitor.INITIALIZER, EVALUATION_ORDER,
				RustUnitType.getInstance());
		main.addNode(call);
		main.addEdge(new SequentialEdge(call, entry));
		main.getEntrypoints().clear();
		main.getEntrypoints().add(call);
	}

	/**
	 * Yields the file of the module declared by {@code mod name;} in the given
	 * module: {@code name.rs}, or else {@code name/mod.rs}, in the directory of
	 * the modules of the given one.
	 */
	private static String moduleFile(RustModule module, String name) throws IOException {
		File file = new File(module.getDirectory(), name + ".rs");
		if (!file.exists())
			file = new File(new File(module.getDirectory(), name), "mod.rs");
		if (!file.exists())
			throw new FileNotFoundException("Unable to find the file of module " + module.qualify(name)
					+ ": neither " + name + ".rs nor " + name + "/mod.rs exist in "
					+ (module.getDirectory() == null ? "the current directory" : module.getDirectory()));
		return file.getPath();
	}

	/**
	 * Records the imports of a {@code use} declaration in the given module,
	 * e.g., {@code use geometry::Point;}, {@code use geometry::{Point, double
	 * as twice};} or {@code use geometry::*;}.
	 */
	private static void declareUse(RustModule module, Use_pathContext ctx) {
		List<String> prefix = new ArrayList<>();
		if (ctx.getChild(0).getText().equals("::"))
			// a path from the crate root (in Rust 2015)
			prefix.add("crate");
		for (Any_identContext segment : ctx.any_ident())
			prefix.add(segment.getText());

		Use_suffixContext suffix = ctx.use_suffix();
		if (ctx.use_item_list() != null)
			declareUses(module, prefix, ctx.use_item_list());
		else if (suffix == null)
			module.addImport(prefix.get(prefix.size() - 1), prefix);
		else if (suffix.rename() != null)
			module.addImport(suffix.rename().ident().getText(), prefix);
		else if (suffix.getChild(1).getText().equals("*"))
			module.addGlob(prefix);
		else if (suffix.use_item_list() != null)
			declareUses(module, prefix, suffix.use_item_list());
	}

	private static void declareUses(RustModule module, List<String> prefix, Use_item_listContext ctx) {
		for (Use_itemContext item : ctx.use_item()) {
			List<String> target = new ArrayList<>(prefix);
			// use geometry::{self} imports geometry
			if (!item.any_ident().getText().equals("self"))
				target.add(item.any_ident().getText());
			if (!target.isEmpty())
				module.addImport(item.rename() != null ? item.rename().ident().getText()
						: target.get(target.size() - 1), target);
		}
	}

	/**
	 * Visits the items of the given module.
	 * 
	 * @param visited the module
	 */
	private void visitModule(RustModule visited) {
		RustModule outer = module;
		module = visited;
		visitMod_body(visited.getBody());
		module = outer;
	}

	@Override
	public Void visitMod_body(Mod_bodyContext ctx) {
		// TODO: skipping for the moment inner_attr

		// extern blocks only declare functions: visiting them first lets the
		// calls to those functions know their return type
		for (ItemContext i : ctx.item())
			if (i.extern_mod() != null)
				visitExtern_mod(i.extern_mod(), locationOf(i, module.getFilePath()));

		for (ItemContext i : ctx.item())
			visitItem(i);

		return null;
	}

	private void visitExtern_mod(Extern_modContext ctx, CodeLocation location) {
		// As of now we are parsing only FFI and external variables, leaving
		// behind external crates
		AbstractClassUnit externUnit = new AbstractClassUnit(location, program, "extern", false);
		for (Foreign_itemContext fi : ctx.foreign_item())
			new RustCodeMemberVisitor(module, externUnit).visitForeign_item(fi);

		// the unit of a module holds no ancestors: the extern functions of a
		// module are attached to the crate root
		Unit unit = module.getUnit();
		((CompilationUnit) (unit instanceof CompilationUnit ? unit : module.getRoot().getUnit()))
				.addAncestor(externUnit);
	}

	@Override
	public Void visitItem(ItemContext ctx) {
		if (ctx.pub_item() != null) {
			visitPub_item(ctx.pub_item());

			// Parse the "#[derive(Copy)]" pragma, which is lost after accessing
			// the struct/enum_decl, so it must be done here.
			// Note that this is probably due to the fact that the g4 grammar
			// expects the parsing to be done on the HIR
			// representation and not the source code itself
			if (ctx.pub_item().struct_decl() != null) {
				String pragma = ctx.getText().split("]")[0];
				if (pragma.contains("Copy")) {
					RustStructType structType = RustStructType
							.get(module.qualify(ctx.pub_item().struct_decl().ident().getText()));
					structType.setCopiable(true);
				}
			}

			if (ctx.pub_item().enum_decl() != null) {
				String pragma = ctx.pub_item().getText().split("]")[0];
				if (pragma.contains("Copy")) {
					RustEnumType enumType = RustEnumType
							.get(module.qualify(ctx.pub_item().enum_decl().ident().getText()));
					enumType.setCopiable(true);
				}
			}
		}

		for (Type t : RustStructType.all())
			program.addUnit(((RustStructType) t).getUnit());

		for (Type t : RustEnumType.all())
			program.addUnit(((RustEnumType) t).getUnit());

		if (ctx.impl_block() != null) {
			// the implemented type, and the implemented trait (if any)
			Pair<Type, Type> implemented = new RustTypeVisitor(module, module.getUnit())
					.visitImpl_what(ctx.impl_block().impl_what());

			CompilationUnit implUnit;
			if (implemented != null && implemented.getLeft() instanceof RustStructType)
				implUnit = ((RustStructType) implemented.getLeft()).getUnit();
			else if (implemented != null && implemented.getLeft() instanceof RustEnumType)
				implUnit = ((RustEnumType) implemented.getLeft()).getUnit();
			else
				throw new UnsupportedOperationException(
						"Impl blocks are supported only for structs and enums: "
								+ ctx.impl_block().impl_what().getText());

			if (implemented.getRight() != null)
				implUnit.addAncestor(((RustTraitType) implemented.getRight()).getUnit());

			List<CFG> implCfg = new RustCodeMemberVisitor(module, implUnit)
					.visitImpl_block(ctx.impl_block());

			for (CFG cfg : implCfg)
				// methods (with self) are called on values (e.g., p.sum()),
				// associated functions on the type (e.g., Point::new())
				if (cfg.getDescriptor().isInstance())
					implUnit.addInstanceCodeMember(cfg);
				else
					implUnit.addCodeMember(cfg);
		}

		if (ctx.item_macro_use() != null)
			// Both macro definitions and calls are here
			// TODO parsing only calls for now
			new RustCodeMemberVisitor(module, module.getUnit()).visitItem_macro_use(ctx.item_macro_use());

		return null;
	}

	@Override
	public Void visitPub_item(Pub_itemContext ctx) {
		if (ctx.struct_decl() != null)
			visitStruct_decl(ctx.struct_decl());

		if (ctx.enum_decl() != null)
			visitEnum_decl(ctx.enum_decl());

		if (ctx.trait_decl() != null)
			visitTrait_decl(ctx.trait_decl());

		if (ctx.fn_decl() != null)
			module.getUnit().addCodeMember(new RustCodeMemberVisitor(module, module.getUnit())
					.visitFn_decl(ctx.fn_decl()));

		if (ctx.mod_decl() != null)
			visitModule(module.getModule(ctx.mod_decl().ident().getText()));

		if (ctx.mod_decl_short() != null)
			visitModule(module.getModule(ctx.mod_decl_short().ident().getText()));

		return null;
	}

	@Override
	public Void visitStruct_decl(Struct_declContext ctx) {
		// TODO skipping ty_params? production
		String name = ctx.ident().getText();
		CompilationUnit structUnit = RustStructType.get(module.qualify(name)).getUnit();

		List<Global> fields = new RustTypeVisitor(module, module.getUnit()).visitStruct_tail(ctx.struct_tail());

		for (Global f : fields)
			structUnit.addInstanceGlobal(f);

		return null;
	}

	@Override
	public Void visitEnum_decl(Enum_declContext ctx) {
		// TODO skipping ty_params? and where_clause?
		String name = ctx.ident().getText();
		RustEnumUnit enumUnit = RustEnumType.get(module.qualify(name)).getUnit();

		if (ctx.enum_variant_list() != null)
			for (Enum_variantContext variant : ctx.enum_variant_list().enum_variant())
				enumUnit.addVariant(variant.enum_variant_main().ident().getText(),
						new RustTypeVisitor(module, module.getUnit()).visitEnum_variant(variant));

		return null;
	}

	@Override
	public Void visitTrait_decl(Trait_declContext ctx) {
		// TODO skipping auto?, ty_params?, colon_bound? and where_clause?
		String name = ctx.ident().getText();
		RustTraitUnit traitUnit = RustTraitType.get(module.qualify(name)).getUnit();

		List<CodeMember> fnDefinitions = new ArrayList<>();
		for (Trait_itemContext traitItemCtx : ctx.trait_item()) {
			RustCodeMemberVisitor visitor = new RustCodeMemberVisitor(module, traitUnit);
			Global constant = visitor.visitTrait_const(traitItemCtx);
			if (constant != null)
				traitUnit.addGlobal(constant);
			else if (traitItemCtx.trait_method_decl() != null)
				fnDefinitions.add(visitor.visitTrait_item(traitItemCtx));
			else
				throw new UnsupportedOperationException(
						"Associated types and macros in traits are not supported: " + traitItemCtx.getText());
		}

		for (CodeMember definition : fnDefinitions)
			if (definition.getDescriptor().isInstance())
				traitUnit.addInstanceCodeMember(definition);
			else if (!(definition instanceof AbstractCodeMember))
				traitUnit.addCodeMember(definition);
		// an associated function with no body (e.g., fn new() -> Self;) is
		// not added, since LiSA has no abstract non-instance code members: it
		// is only called on the types implementing the trait (e.g.,
		// Point::new()), where it is defined

		return null;
	}

}
