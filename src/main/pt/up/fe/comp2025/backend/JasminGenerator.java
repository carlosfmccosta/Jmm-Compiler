package pt.up.fe.comp2025.backend;

import org.specs.comp.ollir.*;
import org.specs.comp.ollir.inst.*;
import org.specs.comp.ollir.tree.TreeNode;
import org.specs.comp.ollir.type.ClassType;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.specs.util.classmap.FunctionClassMap;
import pt.up.fe.specs.util.exceptions.NotImplementedException;
import pt.up.fe.specs.util.utilities.StringLines;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Generates Jasmin code from an OllirResult.
 * <p>
 * One JasminGenerator instance per OllirResult.
 */
public class JasminGenerator {

    private static final String NL = "\n";
    private static final String TAB = "   ";

    private final OllirResult ollirResult;

    List<Report> reports;

    String code;

    Method currentMethod;

    private final JasminUtils types;

    private final FunctionClassMap<TreeNode, String> generators;

    public JasminGenerator(OllirResult ollirResult) {
        this.ollirResult = ollirResult;

        reports = new ArrayList<>();
        code = null;
        currentMethod = null;

        types = new JasminUtils(ollirResult);

        this.generators = new FunctionClassMap<>();
        generators.put(ClassUnit.class, this::generateClassUnit);
        generators.put(Method.class, this::generateMethod);
        generators.put(AssignInstruction.class, this::generateAssign);
        generators.put(SingleOpInstruction.class, this::generateSingleOp);
        generators.put(LiteralElement.class, this::generateLiteral);
        generators.put(Operand.class, this::generateOperand);
        generators.put(BinaryOpInstruction.class, this::generateBinaryOp);
        generators.put(ReturnInstruction.class, this::generateReturn);
        generators.put(GotoInstruction.class, this::generateGotoInst);
        generators.put(ArrayLengthInstruction.class, this::generateArrayLengthInst);
        generators.put(NewInstruction.class, this::generateNewInst);
        generators.put(OpCondInstruction.class, this::generateOpCondInst);
        generators.put(SingleOpCondInstruction.class, this::generateSingleOpCondInst);
        generators.put(UnaryOpInstruction.class, this::generateUnaryOpInst);
        generators.put(InvokeVirtualInstruction.class, this::generateInvokeVirtualInst);
        generators.put(InvokeStaticInstruction.class, this::generateInvokeStaticInst);
        generators.put(InvokeSpecialInstruction.class, this::generateInvokeSpecialInst);



        // Falta a implementar
        generators.put(PutFieldInstruction.class, this::generatePutFieldInst); // Carlos
        generators.put(GetFieldInstruction.class, this::generateGetFiedlInst); // Carlos

    }

    private String generateGotoInst(GotoInstruction gotoInstruction){
        var code = new StringBuilder();
        code.append("goto ").append(gotoInstruction.getLabel()).append(NL);
        return code.toString();
    }

    private String generateArrayLengthInst(ArrayLengthInstruction arrayLengthInstruction){
        var code = new StringBuilder();
        code.append("arraylegth").append(NL);
        return code.toString();
    }

    private String generateNewInst(NewInstruction newInstruction){
        var code = new  StringBuilder();
        var returnTipo = (ClassType)newInstruction.getReturnType();
        code.append("new ").append(returnTipo.getName()).append(NL);

        return code.toString();
    }

    private String generatePutFieldInst(PutFieldInstruction putFieldInstruction) {
        return "";
    }

    private String generateOpCondInst(OpCondInstruction opCondInstruction){
        // todo
        var code = new StringBuilder();
        code.append(generateBinaryOp((BinaryOpInstruction) opCondInstruction.getCondition()));
        code.append("ifne ").append(opCondInstruction.getLabel()).append(NL);
        return code.toString();
    }

    private String generateInvokeVirtualInst(InvokeVirtualInstruction invokeVirtualInstruction){
        var code = new StringBuilder();
        code.append("invokevirtual ");
        var myClass = (ClassType) invokeVirtualInstruction.getCaller().getType();
        var nome = myClass.getName();
        var funcao = ((LiteralElement) invokeVirtualInstruction.getMethodName()).getLiteral();
        code.append(nome).append("/").append(funcao).append("(");
        for(Element argumento : invokeVirtualInstruction.getArguments()){
            String tipo = argumento.getType().toString();
            code.append(types.getJasminType(tipo));
        }
        code.append(")");
        var returnTipo = invokeVirtualInstruction.getReturnType().toString();
        var jasmimTipo = types.getJasminType(returnTipo);
        code.append(jasmimTipo).append(NL);

        return code.toString();
    }

    private String generateSingleOpCondInst(SingleOpCondInstruction singleOpInstruction){
        var code = new StringBuilder();
        SingleOpInstruction condicao = singleOpInstruction.getCondition();
        var operand = (Operand) condicao.getSingleOperand();

        if(operand.isLiteral()){
            var valor = operand.getName();

            if(valor.equals("0")){
                code.append("iconst_0").append(NL);
            } else {
                code.append("iconst_1").append(NL);
            }
        }
        else {
            code.append(apply(operand)).append(NL);
        }
        code.append("ifne ").append(singleOpInstruction.getLabel()).append(NL);
        return code.toString();
    }

    private  String generateInvokeStaticInst(InvokeStaticInstruction invokeStaticInstruction){
        var code = new StringBuilder();
        code.append("invokestatic ");
        var myClass = (ClassType) invokeStaticInstruction.getCaller().getType();
        var nome = myClass.getName();
        var funcao = ((LiteralElement) invokeStaticInstruction.getMethodName()).getLiteral();
        code.append(nome).append("/").append(funcao).append("(");
        for(Element argumento : invokeStaticInstruction.getArguments()){
            String tipo = argumento.getType().toString();
            code.append(types.getJasminType(tipo));
        }
        code.append(")");
        var returnTipo = invokeStaticInstruction.getReturnType().toString();
        var jasmimTipo = types.getJasminType(returnTipo);
        code.append(jasmimTipo).append(NL);

        return code.toString();
    }

    private String generateInvokeSpecialInst(InvokeSpecialInstruction invokeSpecialInstruction){
        var code = new StringBuilder();
        code.append("invokespecial ");
        var myClass = (ClassType) invokeSpecialInstruction.getCaller().getType();
        var nome = myClass.getName();
        code.append(nome).append("/<init>");
        code.append("(").append(")");
        var returnTipo = invokeSpecialInstruction.getReturnType().toString();
        var jasmimTipo = types.getJasminType(returnTipo);
        code.append(jasmimTipo).append(NL);

        return code.toString();
    }

    private String generateGetFiedlInst(GetFieldInstruction getFieldInstruction){
        return  "";
    }

    private String generateUnaryOpInst(UnaryOpInstruction unaryOpInstruction){
        var code = new StringBuilder();
        var tipos = unaryOpInstruction.getOperands();
        var tipo = tipos.get(0);
        if(!tipo.isLiteral()){
            var not = (Operand) tipos.get(0);
            var nome = not.getName();
            var registo = currentMethod.getVarTable().get(nome);
            code.append("iload_").append(registo.getVirtualReg()).append(NL);
        }
        else{
            var literal = (LiteralElement) tipos.get(0);
            var nome2 = literal.getLiteral();
            if(nome2.equals("1")){
                code.append("iconst_1").append(NL);
            }
            else{
                code.append("iconst_0").append(NL);
            }
        }
        code.append("iconst_1").append(NL).append("ixor").append(NL);
        return code.toString();
    }

    private String apply(TreeNode node) {
        var code = new StringBuilder();

        // Print the corresponding OLLIR code as a comment
        //code.append("; ").append(node).append(NL);

        code.append(generators.apply(node));

        return code.toString();
    }


    public List<Report> getReports() {
        return reports;
    }

    public String build() {

        // This way, build is idempotent
        if (code == null) {
            code = apply(ollirResult.getOllirClass());
        }

        return code;
    }


    private String generateClassUnit(ClassUnit classUnit) {

        var code = new StringBuilder();

        // generate class name
        var className = ollirResult.getOllirClass().getClassName();
        code.append(".class ").append(className).append(NL).append(NL);

        // TODO: When you support 'extends', this must be updated
        var fullSuperClass = "java/lang/Object";

        code.append(".super ").append(fullSuperClass).append(NL);

        // generate a single constructor method
        var defaultConstructor = """
                ;default constructor
                .method public <init>()V
                    aload_0
                    invokespecial %s/<init>()V
                    return
                .end method
                """.formatted(fullSuperClass);
        code.append(defaultConstructor);

        // generate code for all other methods
        for (var method : ollirResult.getOllirClass().getMethods()) {

            // Ignore constructor, since there is always one constructor
            // that receives no arguments, and has been already added
            // previously
            if (method.isConstructMethod()) {
                continue;
            }

            code.append(apply(method));
        }

        return code.toString();
    }


    private String generateMethod(Method method) {
        //System.out.println("STARTING METHOD " + method.getMethodName());
        // set method
        currentMethod = method;

        var code = new StringBuilder();

        // calculate modifier
        var modifier = types.getModifier(method.getMethodAccessModifier());

        var methodName = method.getMethodName();

        // TODO: Hardcoded param types and return type, needs to be expanded
        var params = new StringBuilder();
        for(var param : method.getParams()){
            params.append(types.getJasminType(param.getType().toString()));
        }
        var returnType = types.getJasminType(method.getReturnType().toString());

        code.append("\n.method ").append(modifier)
                .append(methodName)
                .append("(" + params + ")" + returnType).append(NL);

        // Add limits
        code.append(TAB).append(".limit stack 99").append(NL);
        code.append(TAB).append(".limit locals 99").append(NL);

        for (var inst : method.getInstructions()) {
            var instCode = StringLines.getLines(apply(inst)).stream()
                    .collect(Collectors.joining(NL + TAB, TAB, NL));

            code.append(instCode);
        }

        code.append(".end method\n");

        // unset method
        currentMethod = null;
        //System.out.println("ENDING METHOD " + method.getMethodName());
        return code.toString();
    }

    private String generateAssign(AssignInstruction assign) {
        var code = new StringBuilder();

        // generate code for loading what's on the right
        code.append(apply(assign.getRhs()));

        // store value in the stack in destination
        var lhs = assign.getDest();

        if (!(lhs instanceof Operand)) {
            throw new NotImplementedException(lhs.getClass());
        }

        var operand = (Operand) lhs;

        // get register
        var reg = currentMethod.getVarTable().get(operand.getName());

        var tipo = assign.getTypeOfAssign().toString();
        if(tipo.equals("INT32") || tipo.equals("BOOLEAN")){
            code.append("istore ").append(reg.getVirtualReg()).append(NL);
        }
        else{
            code.append("astore ").append(reg.getVirtualReg()).append(NL);
        }

        return code.toString();
    }

    private String generateSingleOp(SingleOpInstruction singleOp) {
        return apply(singleOp.getSingleOperand());
    }

    private String generateLiteral(LiteralElement literal) {
        return "ldc " + literal.getLiteral() + NL;
    }

    private String generateOperand(Operand operand) {
        var code = new StringBuilder();
        // get register
        var reg = currentMethod.getVarTable().get(operand.getName());
        var tipo = operand.getType().toString();
        switch (tipo){
            case "INT32":
            case "BOOLEAN":
                code.append("iload ").append(reg.getVirtualReg()).append(NL);
            default:
                code.append("aload ").append(reg.getVirtualReg()).append(NL);
        }
        return code.toString();
    }

    private String generateBinaryOp(BinaryOpInstruction binaryOp) {
        var code = new StringBuilder();

        // load values on the left and on the right
        code.append(apply(binaryOp.getLeftOperand()));
        code.append(apply(binaryOp.getRightOperand()));

        // TODO: Hardcoded for int type, needs to be expanded
        var typePrefix = "i";

        // apply operation
        var op = switch (binaryOp.getOperation().getOpType()) {
            case ADD -> "add";
            case MUL -> "mul";
            case DIV -> "div";
            case SUB -> "sub";
            case LTH -> generateLTH(binaryOp);
            case GTE -> generateLTH(binaryOp);
            default -> throw new NotImplementedException(binaryOp.getOperation().getOpType());
        };

        code.append(typePrefix + op).append(NL);

        return code.toString();
    }

    private String generateLTH(BinaryOpInstruction binaryOpInstruction){
        var code = new StringBuilder();
        String myTrue = "j_true_0";
        String myContinue = "j_end0";

        return code.append("f_icmplt ").append(myTrue).append("\niconst_0\n").append("goto ")
                .append(myContinue).append("\n").append(myTrue).append(":\n").append("iconst_1\n")
                .append(myContinue).append(":").toString();
    }

    private String generateReturn(ReturnInstruction returnInst) {
        var code = new StringBuilder();

        String tipo = returnInst.getReturnType().toString();
        if(tipo.equals("VOID")){
            code.append("return").append(NL);
        }
        else if (tipo.equals("BOOLEAN") || tipo.equals("INT32")){
            code.append("ireturn").append(NL);
        }
        else{
            code.append("areturn").append(NL);
        }
        return code.toString();
    }
}

