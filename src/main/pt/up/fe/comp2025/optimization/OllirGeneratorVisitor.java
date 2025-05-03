package pt.up.fe.comp2025.optimization;

import pt.up.fe.comp.jmm.analysis.table.Symbol;
import pt.up.fe.comp.jmm.analysis.table.SymbolTable;
import pt.up.fe.comp.jmm.analysis.table.Type;
import pt.up.fe.comp.jmm.ast.AJmmVisitor;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp2025.ast.TypeUtils;

import java.util.List;
import java.util.stream.Collectors;

import static pt.up.fe.comp2025.ast.Kind.*;

/**
 * Generates OLLIR code from JmmNodes that are not expressions.
 */
public class OllirGeneratorVisitor extends AJmmVisitor<Void, String> {

    private static final String SPACE = " ";
    private static final String ASSIGN = ":=";
    private final String END_STMT = ";\n";
    private final String NL = "\n";
    private final String L_BRACKET = " {\n";
    private final String R_BRACKET = "}\n";


    private final SymbolTable table;

    private final TypeUtils types;
    private final OptUtils ollirTypes;


    private final OllirExprGeneratorVisitor exprVisitor;

    public OllirGeneratorVisitor(SymbolTable table) {
        this.table = table;
        this.types = new TypeUtils(table);
        this.ollirTypes = new OptUtils(types);
        exprVisitor = new OllirExprGeneratorVisitor(table);
    }


    @Override
    protected void buildVisitor() {

        addVisit(PROGRAM, this::visitProgram);
        addVisit(CLASS_DECL, this::visitClass);
        addVisit(METHOD_DECL, this::visitMethodDecl);
        addVisit(PARAM, this::visitParam);
        addVisit(RETURN_STMT, this::visitReturn);
        addVisit(ASSIGN_STMT, this::visitAssignStmt);
        addVisit("Virgula", this::visitVirgula);
        addVisit("Assignment",  this::visitAssignStmt);
        addVisit("Ifcondition", this::visitIfElseStmt);
        addVisit("Chavetas", this::visitChavetas);
        addVisit("While", this::visitWhileStmt);
        addVisit("Return", this::visitReturn);
        addVisit("ImportDeclaracao", this::visitImport);


        setDefaultVisit(this::defaultVisit);
    }

    // ver getJmmchild
    private String visitVirgula(JmmNode node, Void unused){
        var expressao = exprVisitor.visit(node.getChild(0));
        return expressao.getComputation();
    }

    private String visitAssignStmt(JmmNode node, Void unused) {
        System.out.println("DEBUG AssignStmt node: " + node);
        for (var child : node.getChildren()) {
            System.out.println("  Child: " + child.getKind() + " " + child.getAttributes());
        }

        if (node.getNumChildren() < 2) {
            System.err.println("Error: AssignStmt node expected at least 2 children, but found " + node.getNumChildren());
            return "";
        }

        var left = node.getChild(0);
        var right = node.getChild(1);
        var rhs = exprVisitor.visit(right);
        System.out.println("DEBUG rhs" + rhs );
        System.out.println("DEBUG antes do mm " );
        var methodName = node.getAncestor(METHOD_DECL).get().get("name");
        System.out.println("DEBUG depois do mm " );

        String aux;

        for (Symbol field : table.getFields()) {
            System.out.println("DEBUG for " );
            if (field.getName().equals(left.get("name")) && !(isLocal(left.get("name"), methodName, table))) {
                System.out.println("DEBUG dentro do if " );
                String typeString = ollirTypes.toOllirType(field.getType());
                return "putfield(this, " + field.getName() + typeString + ", " + rhs.getCode() + ").V;\n";
            }
        }



        StringBuilder code = new StringBuilder();
        code.append(rhs.getComputation());

        for (Symbol field : table.getFields()) {
            if (right.hasAttribute("name")) {
                if (field.getName().equals(right.get("name"))) {
                    String label = ollirTypes.nextTemp();
                    aux = label;
                    code.append(label).append(ollirTypes.toOllirType(field.getType())).append(" := ")
                            .append(ollirTypes.toOllirType(field.getType())).append("getfield(this, ").append(right.get("name"))
                            .append(ollirTypes.toOllirType(field.getType())).append(")").append(ollirTypes.toOllirType(field.getType())).append(";\n");

                }
            }
        }

        Type thisType = types.getType(left, table);
        String typeString = ollirTypes.toOllirType(thisType);

        if (left.getKind().equals("ArrayAccess")) {
            var arrayExpr = exprVisitor.visit(left.getChild(0));
            var indexExpr = exprVisitor.visit(left.getChild(1));

            System.out.println("DEBUG arrayExpr.getCode()" + left.getChild(0).get("name") );
            code.append(left.getChild(0).get("name"))
                    .append("[")
                    .append(indexExpr.getCode())
                    .append("]")
                    .append(typeString).append(SPACE)
                    .append(ASSIGN)
                    .append(typeString).append(SPACE)
                    .append(rhs.getCode())
                    .append(END_STMT);

        } else {
            String varName = left.get("name");

            code.append(varName).append(typeString).append(SPACE)
                    .append(ASSIGN).append(typeString).append(SPACE)
                    .append(rhs.getCode()).append(END_STMT);
        }
        System.out.println("DEBUG return:  " + code.toString());
        return code.toString();
    }

    private boolean isLocal(String name, String methodName, SymbolTable table) {
        System.out.println("DEBUG Entrei na funçao isLocal" );
        System.out.println("DEBUG antes do for");
        for (var local : table.getLocalVariables(methodName)) {
            System.out.println("DEBUG depois do for");
            System.out.println("DEBUG variaveis locais : " + local);
            if (local.getName().equals(name)) {
                System.out.println("DEBUG local da return de true");
                return true;
            }
        }
        System.out.println("DEBUG local da return de false");
        return false;
    }

    private boolean isParam(String name, String methodName, SymbolTable table) {
        for (var param : table.getParameters(methodName)) {
            if (param.getName().equals(name)) {
                return true;
            }
        }
        return false;
    }



    private String visitReturn(JmmNode node, Void unused) {
        System.out.println("DEBUG: Estou a visitar um return: " + node);
        StringBuilder code = new StringBuilder();

        //get method's return type from symbol table
        String methodName = node.getAncestor(METHOD_DECL).get().get("name");
        Type retType = table.getReturnType(methodName);
        System.out.println("DEBUG: retType: " + ollirTypes.toOllirType(retType));
        String ollirType = ollirTypes.toOllirType(retType); //return type in ollir format


        var expr = node.getNumChildren() > 0 ? exprVisitor.visit(node.getChild(0)) : OllirExprResult.EMPTY;
         if (node.getChild(0).hasAttribute("name")) {
             if (!(isLocal(node.getChild(0).get("name"), node.getAncestor(METHOD_DECL).get().get("name"), table) || isParam(node.getChild(0).get("name"), node.getAncestor(METHOD_DECL).get().get("name"), table))) {
                 System.out.println("DEBUG: child name: " + node.getChild(0).get("name"));
                 String label = ollirTypes.nextTemp();
                 System.out.println("DEBUG: label: " + label);
                 var nameId = node.getChild(0).get("name");
                 return code.append(label).append(ollirType).append(" :=").append(ollirType).append(" ").append("getfield(this, ")
                         .append(nameId).append(ollirType).append(")").append(ollirType).append(";\n")
                         .append("ret").append(ollirType).append(" ").append(label).append(ollirType).append(";\n").toString();
             }
         }

        code.append(expr.getComputation());
        System.out.println("DEBUG: computation do child 0 do return: " + expr.getComputation());


        code.append("ret").append(ollirType);
        if (!retType.getName().equals("void")) {
            code.append(SPACE).append(expr.getCode());
        }

        code.append(END_STMT);

        return code.toString();
    }

    private String visitParam(JmmNode node, Void unused) {
        System.out.println("DEBUG: Estou a visitar um param (boolean a;): " + node);


        var typeCode = ollirTypes.toOllirType(node.getChild(0));
        var id = node.get("name");

        String code = id + typeCode;

        return code;
    }

    private String visitImport(JmmNode node, Void unused) {
        StringBuilder importPath = new StringBuilder();

        for (var child : node.getChildren()) {
            importPath.append(child.get("name")).append(".");
        }

        importPath.append(node.get("name"));

        return "import " + importPath.toString() + ";\n";
    }


    private String visitMethodDecl(JmmNode node, Void unused) {
        StringBuilder code = new StringBuilder(".method ");

        if (node.hasAttribute("isPublic") && node.get("isPublic").equals("true")) {
            code.append("public ");
        }

        if (node.hasAttribute("name") && node.get("name").equals("main")) {
            code.append("static ");
        }

        // name
        var name = node.get("name");
        code.append(name);
        boolean isMain = node.get("name").equals("main");

        if (isMain) {
            code.append("(args.array.String)");
        } else {
            String paramsCode = node.getChildren(PARAM).stream()
                    .map(this::visit)
                    .collect(Collectors.joining(", "));
            code.append("(").append(paramsCode).append(")");
        }

        // return type
        Type returnType = table.getReturnType(name);
        String ollirReturnType = ollirTypes.toOllirType(returnType);
        code.append(ollirReturnType);
        code.append(L_BRACKET);

        // statements
        var stmtsCode = node.getChildren(STMT).stream()
                .map(this::visit)
                .collect(Collectors.joining("\n   ", "   ", ""));

        if (returnType.getName().equals("void") &&
                node.getChildren(RETURN_STMT).isEmpty()) {
            stmtsCode += "\n   ret.V;";
        }

        // juntar tudo
        code.append(stmtsCode);
        code.append(R_BRACKET).append(NL);

        return code.toString();
    }


    private String visitClass(JmmNode node, Void unused) {

        StringBuilder code = new StringBuilder();

        code.append(NL);
        code.append(table.getClassName());

        var superName = table.getSuper();
        if (superName != null && !superName.isEmpty()) {
            code.append(" extends ").append(superName);
        }

        code.append(L_BRACKET);
        code.append(NL);
        code.append(NL);

        for (Symbol field : table.getFields()) {
            String typeStr = ollirTypes.toOllirType(field.getType());
            code.append(".field public ").append(field.getName()).append(typeStr).append(";").append(NL);
        }

        code.append(buildConstructor());
        code.append(NL);

        for (var child : node.getChildren(METHOD_DECL)) {
            var result = visit(child);
            code.append(result);
        }

        code.append(R_BRACKET);

        return code.toString();
    }

    private String visitIfElseStmt(JmmNode node, Void unused) {

        StringBuilder code = new StringBuilder();

        //criar labels
        String thenLabel = ollirTypes.nextTemp("then");
        String endLabel = ollirTypes.nextTemp("endif");

        //visitar a condição
        var condition = exprVisitor.visit(node.getChild(0));
        code.append(condition.getComputation());

        //if
        code.append("if (")
                .append(condition.getCode())
                .append(") goto ").
                append(thenLabel)
                .append(END_STMT);

        //else block
        if (node.getNumChildren()>2) { //verificar se tem else
            var elseBlock = visit(node.getChild(2));
            code.append(elseBlock);
        }
        code.append("goto ").append(endLabel).append(END_STMT); //skip para o fim

        //if block
        code.append(thenLabel).append(":").append(NL);
        var ifBlock = visit(node.getChild(1));
        code.append(ifBlock);

        //end
        code.append(endLabel).append(":").append(NL);

        return code.toString();
    }

    private String visitChavetas(JmmNode node, Void unused) {
        StringBuilder code = new StringBuilder();
    
        //visitar todos os child nodes
        for (var child : node.getChildren()) {
            code.append(visit(child));
        }
    
        return code.toString();
    }


    private String visitWhileStmt(JmmNode node, Void unused) {
        StringBuilder code = new StringBuilder();

        // labels
        String startLabel = ollirTypes.nextTemp("while");
        String endLabel = ollirTypes.nextTemp("endif");

        //start label
        code.append(startLabel).append(":").append(NL);

        //visitar a condição
        var condition = exprVisitor.visit(node.getChild(0));
        code.append(condition.getComputation());

        //se false, vai para end label
        code.append("if (!.bool ")
                .append(condition.getCode())
                .append(") goto ")
                .append(endLabel)
                .append(END_STMT);

        //visitar loop
        var loop = visit(node.getChild(1));
        code.append(loop);

        //voltar ao inicio do loop
        code.append("goto ").append(startLabel).append(END_STMT);

        //end label
        code.append(endLabel).append(":").append(NL);

        return code.toString();
    }


    private String buildConstructor() {

        return """
                .construct %s().V {
                    invokespecial(this, "<init>").V;
                }
                """.formatted(table.getClassName());
    }


    private String visitProgram(JmmNode node, Void unused) {

        StringBuilder code = new StringBuilder();

        node.getChildren().stream()
                .map(this::visit)
                .forEach(code::append);

        return code.toString();
    }

    /**
     * Default visitor. Visits every child node and return an empty string.
     *
     * @param node
     * @param unused
     * @return
     */
    private String defaultVisit(JmmNode node, Void unused) {

        for (var child : node.getChildren()) {
            visit(child);
        }

        return "";
    }
}
