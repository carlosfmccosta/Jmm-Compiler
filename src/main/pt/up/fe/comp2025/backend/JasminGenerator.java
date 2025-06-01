package pt.up.fe.comp2025.backend;

import org.specs.comp.ollir.*;
import org.specs.comp.ollir.inst.*;
import org.specs.comp.ollir.tree.TreeNode;
import org.specs.comp.ollir.type.ArrayType;
import org.specs.comp.ollir.type.ClassType;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.comp.jmm.report.Report;
import pt.up.fe.specs.util.classmap.FunctionClassMap;
import pt.up.fe.specs.util.exceptions.NotImplementedException;
import pt.up.fe.specs.util.utilities.StringLines;

import java.lang.annotation.ElementType;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static java.util.Map.entry;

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

    private int labelCounter = 0;


    private final Map<String, Integer> stack = Map.ofEntries(
            entry("aload", 1),
            entry("areturn", -1),
            entry("arraylength", 0),
            entry("astore", -1),
            entry("bipush", 1),
            entry("dup", 1),
            entry("getfield", 0),
            entry("goto", 0),
            entry("iadd", -1),
            entry("iaload", -1),
            entry("iand", -1),
            entry("iastore", -3),
            entry("iconst", 1),
            entry("idiv", -1),
            entry("if", -1),
            entry("iinc", 0),
            entry("iload", 1),
            entry("imul", -1),
            entry("ineg", 0),
            entry("invokespecial", 0),
            entry("invokestatic", 1),
            entry("invokevirtual", 0),
            entry("ior", -1),
            entry("ireturn", -1),
            entry("istore", -1),
            entry("isub", -1),
            entry("ixor", -1),
            entry("ldc", 1),
            entry("new", 1),
            entry("newarray", 0),
            entry("pop", -1),
            entry("putfield", -2),
            entry("return", 0),
            entry("sipush", 1)
    );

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

        var operands = arrayLengthInstruction.getOperands();

        if (operands.size() != 1 || !(operands.get(0) instanceof Operand operand)) {
            throw new RuntimeException("Expected exactly one operand of type Operand for arraylength, got: " + operands);
        }

        var reg = currentMethod.getVarTable().get(operand.getName()).getVirtualReg();

        code.append("aload_").append(reg).append(NL);
        code.append("arraylength").append(NL);
        return code.toString();
    }

    private String generateNewInst(NewInstruction newInstruction){
        var code = new  StringBuilder();

        var type = newInstruction.getReturnType();

        if (type instanceof ClassType classType) {
            code.append("new ").append(classType.getName()).append(NL);
        } else if (type instanceof ArrayType arrayType) {
            var elementType = arrayType.getElementType().toString();

            switch (elementType) {
                case "INT32":
                    code.append("newarray int").append(NL);
                    break;
                default:
                    code.append("anewarray ").append(types.getJasminType(arrayType.getElementType().toString())).append(NL);
                    break;
            }

        }
        return code.toString();
    }

    private String generatePutFieldInst(PutFieldInstruction putFieldInstruction) {
        return "";
    }

    private String generateOpCondInst(OpCondInstruction opCondInstruction){
        var code = new StringBuilder();
        var cond = (BinaryOpInstruction) opCondInstruction.getCondition();

        // Carrega os operandos
        code.append(apply(cond.getLeftOperand()));
        code.append(apply(cond.getRightOperand()));

        // Decide qual instrução de salto usar
        String jumpInstr;
        switch (cond.getOperation().getOpType()) {
            case LTH -> jumpInstr = "if_icmplt";
            case GTE -> jumpInstr = "if_icmpge";
            case EQ -> jumpInstr = "if_icmpeq";
            case NEQ -> jumpInstr = "if_icmpne";
            case LTE -> jumpInstr = "if_icmple";
            case GTH -> jumpInstr = "if_icmpgt";
            default -> throw new NotImplementedException(cond.getOperation().getOpType());
        }

        code.append(jumpInstr).append(" ").append(opCondInstruction.getLabel()).append(NL);
        return code.toString();
    }

    private String generateInvokeVirtualInst(InvokeVirtualInstruction invokeVirtualInstruction){
        var code = new StringBuilder();

        if (invokeVirtualInstruction.getCaller() instanceof Operand operand) {
            var reg = currentMethod.getVarTable().get(operand.getName()).getVirtualReg();
            code.append("aload_").append(reg).append(NL);
        } else {
            code.append(apply(invokeVirtualInstruction.getCaller()));
        }

        for (Element arg : invokeVirtualInstruction.getArguments()) {
            if (arg instanceof Operand operand) {
                var reg = currentMethod.getVarTable().get(operand.getName()).getVirtualReg();
                var tipo = operand.getType().toString();
                if (tipo == "INT32" || tipo == "Boolean") {
                    code.append("iload_").append(reg).append(NL);
                } else {
                    code.append(apply(arg));
                }
            }
        }

        var methodName = ((LiteralElement) invokeVirtualInstruction.getMethodName()).getLiteral();
        var classType = (ClassType) invokeVirtualInstruction.getCaller().getType();

        code.append("invokevirtual ").append(classType.getName()).append("/").append(methodName).append("(");

        for (Element arg : invokeVirtualInstruction.getArguments()) {
            code.append(types.getJasminType(arg.getType().toString()));
        }

        code.append(")").append(types.getJasminType(invokeVirtualInstruction.getReturnType().toString())).append(NL);

        return code.toString();
    }

    private String generateSingleOpCondInst(SingleOpCondInstruction singleOpInstruction){
        var code = new StringBuilder();

        var condicao = singleOpInstruction.getCondition().getSingleOperand();
        if (condicao instanceof LiteralElement lit) {
            code.append(generateLiteral(lit));

        } else if (condicao instanceof Operand operand) {
            code.append(generateOperand(operand));
        }

        code.append("ifne ").append(singleOpInstruction.getLabel()).append(NL);
        return code.toString();
    }

    private  String generateInvokeStaticInst(InvokeStaticInstruction invokeStaticInstruction){
        var code = new StringBuilder();

        for (var arg : invokeStaticInstruction.getArguments()) {
            code.append(apply(arg));
        }
        code.append("invokestatic ");
        var myClass = (ClassType) invokeStaticInstruction.getCaller().getType();
        var nome = ((Operand)invokeStaticInstruction.getCaller()).getName();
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
        if (method.getMethodName().equals("main")) {
            modifier += "static ";
        }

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
        // corrigir o stack
        code.append(TAB).append(".limit stack ").append(computeMaxStack(method)).append(NL);

        int maxLocal = 0;
        for (var desc : method.getVarTable().values()) {
            maxLocal = Math.max(maxLocal, desc.getVirtualReg() + 1);
        }
        code.append(TAB).append(".limit locals ").append(maxLocal).append(NL);

        for (var inst : method.getInstructions()) {
            // Add label if any
            for (var entry : method.getLabels().entrySet()) {
                if (entry.getValue() == inst) {
                    code.append(entry.getKey()).append(":").append(NL);
                    break;
                }
            }

            var instCode = new StringBuilder();

            if (inst instanceof ReturnInstruction retInst && retInst.getOperand().isPresent()) {
                instCode.append(apply(retInst.getOperand().get()));
            }

            instCode.append(apply(inst));

            var formatted = StringLines.getLines(instCode.toString()).stream().collect(Collectors.joining(NL + TAB, TAB, NL));

            code.append(formatted);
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

        if (operand.getName().startsWith("temp")) {
            return code.toString();
        }

        // get register
        var reg = currentMethod.getVarTable().get(operand.getName());

        if (reg.getVarType() instanceof ArrayType) {
            code.append("astore_").append(reg.getVirtualReg()).append(NL);
        } else {
            var tipo = reg.getVarType().toString();
            if (tipo.equals("INT32") || tipo.equals("BOOLEAN")) {
                int regIndex = reg.getVirtualReg();
                if (tipo.equals("INT32") || tipo.equals("BOOLEAN")) {
                    if (regIndex >= 0 && regIndex <= 3) {
                        code.append("istore_").append(regIndex).append(NL);
                    } else {
                        code.append("istore ").append(regIndex).append(NL);
                    }
                } else {
                    if (regIndex >= 0 && regIndex <= 3) {
                        code.append("astore_").append(regIndex).append(NL);
                    } else {
                        code.append("astore ").append(regIndex).append(NL);
                    }
                }

            } else {
                code.append("astore_").append(reg.getVirtualReg()).append(NL);
            }
        }


        return code.toString();
    }

    private String generateSingleOp(SingleOpInstruction singleOp) {
        return apply(singleOp.getSingleOperand());
    }

    private String generateLiteral(LiteralElement literal) {
        var value = literal.getLiteral();

        try {
            int intValue = Integer.parseInt(value);
            if (intValue >= -1 && intValue <= 5) {
                return "iconst_" + intValue + NL;
            } else if (intValue >= -128 && intValue <= 127) {
                return "bipush " + intValue + NL;
            } else {
                return "ldc " + intValue + NL;
            }
        } catch (NumberFormatException e) {
            // Se não for inteiro, trata como antes
            return "ldc " + value + NL;
        }
    }

    private String generateOperand(Operand operand) {
        var code = new StringBuilder();
        // get register
        var reg = currentMethod.getVarTable().get(operand.getName());
        var tipo = operand.getType().toString();
        switch (tipo){
            case "INT32":
            case "BOOLEAN":
                int regIndex = reg.getVirtualReg();
                if (regIndex >= 0 && regIndex <= 3) {
                    code.append("iload_").append(regIndex).append(NL);
                } else {
                    code.append("iload ").append(regIndex).append(NL);
                }
                break;
            default:
                code.append("aload_").append(reg.getVirtualReg()).append(NL);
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
            case GTE -> generateGTE(binaryOp);
            default -> throw new NotImplementedException(binaryOp.getOperation().getOpType());
        };

        code.append(typePrefix + op).append(NL);

        return code.toString();
    }

    private Object generateGTE(BinaryOpInstruction binaryOp) {
        var code = new StringBuilder();
        String myTrue = "j_true_0";
        String myContinue = "j_end0";

        return code.append("f_icmpgte ").append(myTrue).append("\niconst_0\n").append("goto ")
                .append(myContinue).append("\n").append(myTrue).append(":\n").append("iconst_1\n")
                .append(myContinue).append(":").toString();
    }

    private String generateLTH(BinaryOpInstruction binaryOpInstruction){
        var code = new StringBuilder();
        String labelId = String.valueOf(labelCounter++);
        String myTrue = "j_true_" + labelId;
        String myContinue = "j_end_" + labelId;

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


    private int computeMaxStack(Method method) {
        int maxStack = 0;
        int currentStack = 0;

        for (var inst : method.getInstructions()) {
            String jasminCode = apply(inst);
            for (String line : jasminCode.split("\n")) {
                String[] parts = line.trim().split("\\s+");
                if (parts.length == 0) continue;
                String instr = parts[0];
                if (instr.contains("_")) {
                    instr = instr.split("_")[0];
                }
                Integer effect = stack.get(instr);
                if (effect != null) {
                    currentStack += effect;
                    if (currentStack > maxStack) {
                        maxStack = currentStack;
                    }
                    if (currentStack < 0) {
                        currentStack = 0;
                    }
                }
            }
        }
        return Math.max(1, maxStack);
    }
}