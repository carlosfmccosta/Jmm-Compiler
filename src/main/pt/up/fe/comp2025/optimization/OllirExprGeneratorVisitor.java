package pt.up.fe.comp2025.optimization;

import com.sun.source.tree.NewArrayTree;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ast.PreorderJmmVisitor;
import pt.up.fe.comp2025.ast.TypeUtils;

import javax.print.DocFlavor;
import java.lang.reflect.Array;
import java.util.ArrayList;

import static pt.up.fe.comp2025.ast.Kind.*;

/**
 * Generates OLLIR code from JmmNodes that are expressions.
 */
public class OllirExprGeneratorVisitor extends PreorderJmmVisitor<Void, OllirExprResult> {

    private static final String SPACE = " ";
    private static final String ASSIGN = ":=";
    private final String END_STMT = ";\n";

    private final SymbolTable table;

    private final TypeUtils types;
    private final OptUtils ollirTypes;


    public OllirExprGeneratorVisitor(SymbolTable table) {
        this.table = table;
        this.types = new TypeUtils(table);
        this.ollirTypes = new OptUtils(types);
    }


    @Override
    protected void buildVisitor() {
        addVisit(VAR_REF_EXPR, this::visitVarRef);
        addVisit(BINARY_EXPR, this::visitBinExpr);
        addVisit(INTEGER_LITERAL, this::visitInteger);
        addVisit("BooleanLiteral", this::visitBooleanLiteral);
        addVisit("VarRefExpr", this::visitVarRefExpr);
        addVisit("Parentesis", this::visitParentesis);
        addVisit("Negation", this::visitNegation);
        addVisit("ArrayDeclaration", this::visitArrayDeclaration);
        addVisit("ID", this::visitID);
        addVisit("Length", this::visitLength);
        addVisit("ArrayAccess", this::visitArrayAccess);
        addVisit("Function", this::visitFunction);
        addVisit("FunctionCall", this::visitFunctionCall);
        addVisit("BinaryOp", this::visitBinExpr);
        addVisit("And", this::visitAnd);
        addVisit("Less", this::visitBinExpr);

//        setDefaultVisit(this::defaultVisit);
    }

    private OllirExprResult visitBooleanLiteral(JmmNode node, Void unused) {
        String valor;
        if (node.get("value").equals("true")) {
            valor = "1.bool";
        } else {
            valor = "0.bool";
        }
        return new OllirExprResult(valor);
    }

    private OllirExprResult visitVarRefExpr(JmmNode node, Void unused) {
        Type tipo = types.getType(node, table);
        return new OllirExprResult(node.get("name") + ollirTypes.toOllirType(tipo));

    }

    private OllirExprResult visitParentesis(JmmNode node, Void unused){
        return visit(node.getChild(0));
    }

    private OllirExprResult visitNegation(JmmNode node, Void unused){
        StringBuilder computation = new StringBuilder();
        var child = visit(node.getChild(0));
        String tipo = ".bool";
        String code = ollirTypes.nextTemp() + tipo;

        computation.append(child.getComputation());
        computation.append(code).append(" :=");
        computation.append(tipo).append(" !").append(tipo).append(" ");
        computation.append(child.getCode()).append(END_STMT);

        return new OllirExprResult(code, computation);
    }

    //ver o nextemp
    private OllirExprResult visitArrayDeclaration(JmmNode node, Void unused){
        StringBuilder computation = new StringBuilder();
        var child = visit(node.getChild(0));

        String tipo = ".array.i32";
        String code = ollirTypes.nextTemp("tmp") + tipo;

        computation.append(child.getComputation());
        computation.append(code).append(" :=").append(tipo);
        computation.append(" new(array, ").append(child.getCode());
        computation.append(")").append(tipo).append(END_STMT);

        return new OllirExprResult(code, computation);
    }

    private OllirExprResult visitID(JmmNode node, Void unused){
        StringBuilder computation = new StringBuilder();
        var tipo = node.get("name");
        var code = ollirTypes.nextTemp("tmp") + "." + tipo;

        computation.append(code).append(" :=.").append(tipo).append(" new(");
        computation.append(tipo).append(").").append(tipo).append(END_STMT);

        computation.append("invokespecial(").append(code);
        computation.append(", \"<init>\").V").append(END_STMT);

        return new OllirExprResult(code, computation);
    }

    private OllirExprResult visitLength(JmmNode node, Void unused){
        StringBuilder computation = new StringBuilder();
        var child = visit(node.getChild(0));

        String tipo = ".i32";
        String code = ollirTypes.nextTemp("tmp") + tipo;

        computation.append(child.getComputation());
        computation.append(code).append(" :=").append(tipo);
        computation.append(" arraylength(").append(child.getCode());
        computation.append(")").append(tipo).append(END_STMT);

        return new OllirExprResult(code, computation);
    }

    private OllirExprResult visitFunctionCall (JmmNode node, Void unused){
        JmmNode first = node.getChild(0);

        if (first.isInstance("This")) {
            return visitThisExpr(node);
        }

        // (new A()).foo();
        if (first.isInstance("Parentesis")) {
            return visitAuxFunctionCall(node);
        }


        for (String my_import : table.getImports()) {
            if (my_import.endsWith("." + first.get("name")) || my_import.equals(first.get("name"))) {
                return visitImports(node);
            }
        }

        return  visitAuxFunctionCall(node);
    }

    private OllirExprResult visitImports(JmmNode node){
        StringBuilder computation = new StringBuilder();
        String tipo = ollirTypes.toOllirType(getReturnType(node));
        var code = ollirTypes.nextTemp("tmp") + tipo;

        ArrayList<OllirExprResult> argumentos = new ArrayList<>();
        for(int i = 1; i < node.getNumChildren(); i++){
            argumentos.add(visit(node.getChild(i)));
        }

        for (var argumento : argumentos){
            computation.append(argumento.getComputation());
        }

        String my_import = node.getChild(0).get("name");

        if(!tipo.equals(".V")){
            computation.append(code).append(" :=").append(tipo).append(" ");
        }

        computation.append("invokestatic(").append(my_import).append(", \"");
        computation.append(node.get("name")).append("\"");

        for(var argumeto : argumentos){
            computation.append(", ").append(argumeto.getCode());
        }

        computation.append(")").append(tipo).append(END_STMT);

        return new OllirExprResult(code, computation.toString());
    }

    private OllirExprResult visitAuxFunctionCall (JmmNode node) {
        StringBuilder computation = new StringBuilder();
        String tipo = ollirTypes.toOllirType(getReturnType(node));
        var code = ollirTypes.nextTemp("tmp") + tipo;

        ArrayList<OllirExprResult> args = new ArrayList<>();
        for (int i = 1; i < node.getNumChildren(); i++) {
            args.add(visit(node.getChild(i)));
        }

        for (var arg : args) {
            computation.append(arg.getComputation());
        }

        OllirExprResult expr = visit(node.getChild(0));
        computation.append(expr.getComputation());
        String caller = expr.getCode();
        String varType = ollirTypes.toOllirType(TypeUtils.getType(node.getChild(0), table));

        if (!tipo.equals(".V")) {
            computation.append(code).append(" :=").append(tipo).append(" ");
        }

        computation.append("invokevirtual(").append(caller);
        computation.append(", \"");
        computation.append(node.get("name")).append("\"");

        for (var arg: args) {
            computation.append(", ").append(arg.getCode());
        }

        computation.append(")").append(tipo).append(END_STMT);

        return new OllirExprResult(code, computation.toString());
    }

    // Verificar se esta certo
    private  OllirExprResult visitThisExpr(JmmNode node){
        String nome = node.get("name");
        var my_fields = table.getFields();
        var methods = table.getMethods();

        for(var my_field : my_fields){
            if(my_field.getName().equals(nome)){
                String tipo = ollirTypes.toOllirType(my_field.getType());
                return  visitField(node, tipo);
            }
        }
        return visitMethod(node);
    }

    private OllirExprResult visitField (JmmNode node , String tipo){
        StringBuilder computation = new StringBuilder();
        var code = ollirTypes.nextTemp("tmp") + tipo;
        computation.append(code).append(" :=");
        computation.append(tipo).append(" getfield(");
        computation.append("this, ");
        computation.append(node.get("name"));
        computation.append(tipo).append(")").append(tipo).append(END_STMT);

        return  new OllirExprResult(code, computation);
    }

    private OllirExprResult visitMethod(JmmNode node){
        StringBuilder computation = new StringBuilder();
        String nome = node.get("name");
        String tipo = ollirTypes.toOllirType(table.getReturnType(nome));
        var code = ollirTypes.nextTemp("tmp") + tipo;

        ArrayList<OllirExprResult> argumentos = new ArrayList<>();
        for(int i = 1; i < node.getNumChildren(); i++){
            argumentos.add(visit(node.getChild(i)));
        }

        for (var argumento : argumentos){
            computation.append(argumento.getComputation());
        }

        if(!tipo.equals(".V")){
            computation.append(code).append(" :=").append(tipo).append(" ");
        }

        computation.append("invokevirtual(this, \"");
        computation.append(nome).append("\"");

        for (var argumento : argumentos){
            computation.append(", ").append(argumento.getCode());
        }

        computation.append(")").append(tipo).append(END_STMT);

        return new OllirExprResult(code, computation);
    }

    private Type getReturnType(JmmNode node) {
        JmmNode pai = node.getParent();

        if (pai.isInstance("Assignment")) {
            return TypeUtils.getType(pai.getChild(0), table);
        }

        var returnType = table.getReturnType(node.get("name"));

        if (returnType != null) {
            return returnType;
        }

        // adicionar o if do lengrh quando mudarmos na gramatica

        if (pai.isInstance("BinaryOp")) {
            return TypeUtils.getExprType(pai); // verificar se o argumento da getExprType é mesmo o pai
        }

        if (pai.isInstance("FunctionCall")) {
            var parameters = table.getParameters(pai.get("name"));
            for (int i = 0; i < parameters.size() + 1; i++) {
                if (pai.getChild(i+1).equals(node)) {
                    return parameters.get(i).getType();
                }
            }
        }

        if (pai.isInstance("Parentesis")) {
            return getReturnType(pai);
        }

        return TypeUtils.getExprType(pai);
    }


    private OllirExprResult visitArrayAccess(JmmNode node, Void unused){
        StringBuilder computation = new StringBuilder();
        var childleft = visit(node.getChild(0));
        var childright = visit(node.getChild(1));

        String tipo = ".i32";
        String code = ollirTypes.nextTemp("tmp") + tipo;

        computation.append(childleft.getComputation()).append(childright.getComputation());
        computation.append(code).append(" :=").append(tipo);
        computation.append(" ").append(childleft.getCode());
        computation.append("[").append(childright.getCode()).append("]");
        computation.append(tipo).append(END_STMT);

        return new OllirExprResult(code, computation);
    }
    private OllirExprResult visitFunction(JmmNode node, Void unused){
        StringBuilder computation = new StringBuilder();
        int num_childs = node.getNumChildren();

        String tipo = ".array.i32";
        String code = ollirTypes.nextTemp("tmp") + tipo;

        ArrayList<OllirExprResult> expressoes = new ArrayList<>();
        for(var child : node.getChildren()){
            expressoes.add(visit(child));
        }

        for(var expressao : expressoes){
            computation.append(expressao.getComputation());
        }

        computation.append(code).append(tipo).append(" :=").append(tipo);
        computation.append(" new(array, ").append(num_childs);
        computation.append(".i32)").append(tipo).append(END_STMT);

        for(int i = 0; i < num_childs; i++){
            computation.append(code).append("[");
            computation.append(i).append(".i32].i32 :=.i32 ");
            computation.append(expressoes.get(i).getCode()).append(END_STMT);
        }

        return new OllirExprResult(code + tipo, computation);
    }

    private OllirExprResult visitInteger(JmmNode node, Void unused) {
        var intType = TypeUtils.newIntType();
        String ollirIntType = ollirTypes.toOllirType(intType);
        String code = node.get("value") + ollirIntType;
        return new OllirExprResult(code);
    }

    private OllirExprResult visitAnd(JmmNode node, Void unused){
        StringBuilder computation = new StringBuilder();

        OllirExprResult my_left = visit(node.getChild(0));
        OllirExprResult my_right = visit(node.getChild(1));

        String code = ollirTypes.nextTemp() + ".bool";
        String true_cond = ollirTypes.nextTemp("then");
        String fim = ollirTypes.nextTemp("endif");

        computation.append(my_left.getComputation());

        computation.append("if (").append(my_left.getCode()).append(") goto ").append(true_cond).append(";\n");
        computation.append("and").append(code).append(" :=.bool 0.bool;\n");
        computation.append("goto ").append(fim).append(";\n");

        computation.append(true_cond).append(":\n");
        computation.append(my_right.getComputation());
        computation.append(code).append(" :=.bool ").append(my_right.getCode()).append(";\n");
        computation.append(fim).append(":\n");

        return new OllirExprResult(code, computation.toString());
    }


    private OllirExprResult visitBinExpr(JmmNode node, Void unused) {
        System.out.println("DEBUG: Estou a visitar um binário: " + node);

        for (var child : node.getChildren()) {
            System.out.println("  Child: " + child.getKind() + " " + child.getAttributes());
        }

        var lhs = visit(node.getChild(0));
        var rhs = visit(node.getChild(1));

        StringBuilder computation = new StringBuilder();

        // code to compute the children
        computation.append(lhs.getComputation());
        computation.append(rhs.getComputation());

        // code to compute self
        System.out.println("DEBUG: antes do resType: ");
        Type resType = types.getType(node, table);
        System.out.println("DEBUG: resType: ");
        String resOllirType = ollirTypes.toOllirType(resType);
        System.out.println("DEBUG: depois do resOllirType: ");
        String code = ollirTypes.nextTemp("tmp") + resOllirType;
        System.out.println("DEBUG: depois do code: ");

        computation.append(code).append(SPACE)
                .append(ASSIGN).append(resOllirType).append(SPACE)
                .append(lhs.getCode()).append(SPACE);

        String operator = node.get("op");
        String formattedOperator;

        switch (operator) {
            case "+", "-", "*", "/" -> formattedOperator = operator + ".i32";
            case "<" -> formattedOperator = "<.bool";
            case "&&" -> formattedOperator = "&&.bool";
            default -> throw new RuntimeException("Operador binário não suportado: " + operator);
        }

        computation.append(formattedOperator).append(SPACE)
                .append(rhs.getCode()).append(END_STMT);

        return new OllirExprResult(code, computation);
    }

    private OllirExprResult visitVarRef(JmmNode node, Void unused) {
        var id = node.get("name");
        Type type = types.getExprType(node);
        String ollirType = ollirTypes.toOllirType(type);

        StringBuilder computation = new StringBuilder();

        boolean isField = table.getFields().stream()
                .anyMatch(field -> field.getName().equals(id));

        if (isField) {
            String temp = ollirTypes.nextTemp("tmp") + ollirType;
            computation.append(temp).append(" :=").append(ollirType)
                    .append(" getfield(this, ").append(id).append(ollirType)
                    .append(")").append(ollirType).append(";\n");

            return new OllirExprResult(temp, computation.toString());
        }

        // se for variável local ou parâmetro
        return new OllirExprResult(id + ollirType);
    }

    /**
     * Default visitor. Visits every child node and return an empty result.
     *
     * @param node
     * @param unused
     * @return
     */
    private OllirExprResult defaultVisit(JmmNode node, Void unused) {

        for (var child : node.getChildren()) {
            visit(child);
        }

        return OllirExprResult.EMPTY;
    }

}
