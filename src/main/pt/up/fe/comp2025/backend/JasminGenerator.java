package pt.up.fe.comp2025.backend;

import org.specs.comp.ollir.ClassUnit;
import org.specs.comp.ollir.LiteralElement;
import org.specs.comp.ollir.Method;
import org.specs.comp.ollir.Operand;
import org.specs.comp.ollir.inst.*;
import org.specs.comp.ollir.tree.TreeNode;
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


        // Falta a implementar
        generators.put(NewInstruction.class, this::generateNewInst);
        generators.put(PutFieldInstruction.class, this::generatePutFieldInst); // Carlos
        generators.put(OpCondInstruction.class, this::generateOpCondInst);
        generators.put(InvokeVirtualInstruction.class, this::generateInvokeVirtualInst);
        generators.put(SingleOpInstruction.class, this::generateSingleOpInst);
        generators.put(InvokeStaticInstruction.class, this::generateInvokeStaticInst);
        generators.put(InvokeSpecialInstruction.class, this::generateInvokeSpecialInst);
        generators.put(GetFieldInstruction.class, this::generateGetFiedlInst); // Carlos
        generators.put(UnaryOpInstruction.class, this::generateUnaryOpInst);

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
        return "";
    }

    private String generatePutFieldInst(PutFieldInstruction putFieldInstruction) {
        return "";
    }

    private String generateOpCondInst(OpCondInstruction opCondInstruction){
        return "";
    }

    private String generateInvokeVirtualInst(InvokeVirtualInstruction invokeVirtualInstruction){
        return "";
    }

    private String generateSingleOpInst(SingleOpInstruction singleOpInstruction){
        return  "";
    }

    private  String generateInvokeStaticInst(InvokeStaticInstruction invokeStaticInstruction){
        return "";
    }

    private String generateInvokeSpecialInst(InvokeSpecialInstruction invokeSpecialInstruction){
        return "";
    }

    private String generateGetFiedlInst(GetFieldInstruction getFieldInstruction){
        return  "";
    }

    private String generateUnaryOpInst(UnaryOpInstruction unaryOpInstruction){
        return  "";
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
            default -> throw new NotImplementedException(binaryOp.getOperation().getOpType());
        };

        code.append(typePrefix + op).append(NL);

        return code.toString();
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
