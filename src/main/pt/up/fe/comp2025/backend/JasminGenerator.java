package pt.up.fe.comp2025.backend;

import org.specs.comp.ollir.*;
import org.specs.comp.ollir.inst.*;
import org.specs.comp.ollir.tree.TreeNode;
import org.specs.comp.ollir.type.*;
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

    private int labelCounter = 0;

    private int stack = 0;
    private int maxStack = 0;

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

    private void stackUp(int n) {
        stack += n;

        if (stack > maxStack) maxStack = stack;
    }

    private String generateGotoInst(GotoInstruction gotoInstruction){
        var code = new StringBuilder();
        code.append("goto ").append(gotoInstruction.getLabel()).append(NL);
        return code.toString();
    }

    private String generateArrayLengthInst(ArrayLengthInstruction arrayLengthInstruction){
        var code = new StringBuilder();

        var op = (Operand) arrayLengthInstruction.getOperands().get(0);
        var opVar = currentMethod.getVarTable().get(op.getName());
        int idx = opVar.getVirtualReg();

        if (idx >= 0 && idx <= 3){
            code.append("aload_").append(idx).append(NL);
        } else {
            code.append("aload ").append(idx).append(NL);
        }
        stackUp(1);

        code.append("arraylength").append(NL);
        return code.toString();
    }

    private String generateNewInst(NewInstruction newInstruction){
        var code = new StringBuilder();
        var returnType = newInstruction.getReturnType();

        if (returnType instanceof ClassType) {
            var classType = (ClassType) returnType;
            code.append("new ").append(classType.getName()).append(NL);
            stackUp(1);

            code.append("dup").append(NL);
            stackUp(1);

        } else if (returnType instanceof ArrayType) {
            var arrayType = (ArrayType) returnType;
            var elementType = arrayType.getElementType().toString();
            if (elementType.equals("INT32")) {
                code.append("newarray int").append(NL);
            } else if (elementType.equals("BOOLEAN")) {
                code.append("newarray boolean").append(NL);
            } else {
                code.append("anewarray ").append(elementType).append(NL);
            }
        } else {
            throw new NotImplementedException(returnType.getClass());
        }

        return code.toString();
    }

    private String generatePutFieldInst(PutFieldInstruction putFieldInstruction) {

        var code = new StringBuilder();

        code.append(apply(putFieldInstruction.getObject()));
        code.append(apply(putFieldInstruction.getValue()));

        String className = ollirResult.getOllirClass().getClassName();
        String fieldName = putFieldInstruction.getField().getName();
        String fieldType = types.getJasminType(putFieldInstruction.getField().getType().toString());

        code.append("putfield ").append(className).append("/").append(fieldName).append(" ").append(fieldType).append(NL);

        stackUp(-2);

        return code.toString();


    }

    private String generateOpCondInst(OpCondInstruction opCondInstruction){
        var code = new StringBuilder();
        var cond = opCondInstruction.getCondition();
        if (cond instanceof BinaryOpInstruction binOp) {
            var opType = binOp.getOperation().getOpType();

            if (binOp.getRightOperand() instanceof LiteralElement rightLit
                    && rightLit.getLiteral().equals("0")) {
                code.append(apply(binOp.getLeftOperand()));
                switch (opType) {
                    case LTH: code.append("iflt "); break;
                    case GTE: code.append("ifge "); break;
                    case EQ:  code.append("ifeq "); break;
                    case NEQ: code.append("ifne "); break;
                    default: break;
                }
                code.append(opCondInstruction.getLabel()).append(NL);
                stackUp(-1);
                return code.toString();
            }

            if (binOp.getLeftOperand() instanceof LiteralElement leftLit
                    && leftLit.getLiteral().equals("0")) {
                code.append(apply(binOp.getRightOperand()));
                switch (opType) {
                    case LTH: code.append("ifgt "); break;
                    case GTE: code.append("ifle "); break;
                    case EQ:  code.append("ifeq "); break;
                    case NEQ: code.append("ifne "); break;
                    default: break;
                }
                code.append(opCondInstruction.getLabel()).append(NL);
                stackUp(-1);
                return code.toString();
            }
            code.append(apply(binOp.getLeftOperand()));
            code.append(apply(binOp.getRightOperand()));
            switch (opType) {
                case LTH: code.append("if_icmplt "); break;
                case GTE: code.append("if_icmpge "); break;
                case EQ:  code.append("if_icmpeq "); break;
                case NEQ: code.append("if_icmpne "); break;
                default: break;
            }
            code.append(opCondInstruction.getLabel()).append(NL);
            stackUp(-2);
            return code.toString();
        }
        code.append(generateBinaryOp((BinaryOpInstruction) cond));
        stackUp(1);
        code.append("ifne ").append(opCondInstruction.getLabel()).append(NL);
        stackUp(-1); // ifne pops the value
        return code.toString();
    }

    private String generateInvokeVirtualInst(InvokeVirtualInstruction invokeVirtualInstruction){
        var code = new StringBuilder();

        code.append(apply(invokeVirtualInstruction.getCaller()));

        for(Element argumento : invokeVirtualInstruction.getArguments()){
            code.append(apply(argumento));
        }

        int numArgs = invokeVirtualInstruction.getArguments().size();

        var myClass = (ClassType) invokeVirtualInstruction.getCaller().getType();
        var nome = myClass.getName();
        var funcao = ((LiteralElement) invokeVirtualInstruction.getMethodName()).getLiteral();
        code.append("invokevirtual ")
                .append(nome).append("/").append(funcao).append("(");
        for(Element argumento : invokeVirtualInstruction.getArguments()){
            String tipo = argumento.getType().toString();
            code.append(types.getJasminType(tipo));
        }
        code.append(")");
        var returnTipo = invokeVirtualInstruction.getReturnType().toString();
        var jasmimTipo = types.getJasminType(returnTipo);
        code.append(jasmimTipo).append(NL);

        stackUp(-(1 + numArgs));

        if (!jasmimTipo.equals("V")) {
            stackUp(1); //return
        }

        return code.toString();
    }

    private String generateSingleOpCondInst(SingleOpCondInstruction singleOpInstruction){
        var code = new StringBuilder();
        SingleOpInstruction condicao = singleOpInstruction.getCondition();
        var singleOperand = condicao.getSingleOperand();

        if (singleOperand instanceof LiteralElement) {
            code.append(generateLiteral((LiteralElement) singleOperand));
        } else if (singleOperand instanceof Operand) {
            code.append(apply(singleOperand));
        }
        stackUp(1);


        code.append("ifne ").append(singleOpInstruction.getLabel()).append(NL);
        stackUp(-1);


        return code.toString();
    }

    private  String generateInvokeStaticInst(InvokeStaticInstruction invokeStaticInstruction){
        var code = new StringBuilder();

        for(Element argumento : invokeStaticInstruction.getArguments()){
            code.append(apply(argumento));
        }
        int numArgs = invokeStaticInstruction.getArguments().size();


        code.append("invokestatic ");

        var caller = (Operand) invokeStaticInstruction.getCaller();
        var nome = caller.getName();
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

        stackUp(-numArgs);

        if (!jasmimTipo.equals("V")) {
            stackUp(1);
        }

        return code.toString();
    }

    private String generateInvokeSpecialInst(InvokeSpecialInstruction invokeSpecialInstruction){
        var code = new StringBuilder();

        code.append(apply(invokeSpecialInstruction.getCaller()));


        for (Element arg : invokeSpecialInstruction.getArguments()) {
            code.append(apply(arg));
        }

        int numArgs = invokeSpecialInstruction.getArguments().size();

        code.append("invokespecial ");
        var myClass = (ClassType) invokeSpecialInstruction.getCaller().getType();
        var nome = myClass.getName();
        code.append(nome).append("/<init>(");
        for (Element arg : invokeSpecialInstruction.getArguments()) {
            code.append(types.getJasminType(arg.getType().toString()));
        }
        code.append(")");
        var returnTipo = invokeSpecialInstruction.getReturnType().toString();
        var jasmimTipo = types.getJasminType(returnTipo);
        code.append(jasmimTipo).append(NL);

        stackUp(-(1 + numArgs));

        return code.toString();
    }

    private String generateGetFiedlInst(GetFieldInstruction getFieldInstruction){
        var code = new StringBuilder();

        code.append(apply(getFieldInstruction.getObject()));

        String className = ollirResult.getOllirClass().getClassName();
        String fieldName = getFieldInstruction.getField().getName();
        String fieldType = types.getJasminType(getFieldInstruction.getField().getType().toString());

        code.append("getfield ")
                .append(className)
                .append("/")
                .append(fieldName)
                .append(" ")
                .append(fieldType)
                .append(NL);

        return code.toString();
    }

    private String generateUnaryOpInst(UnaryOpInstruction unaryOpInstruction){
        var code = new StringBuilder();
        var tipos = unaryOpInstruction.getOperands();
        var tipo = tipos.get(0);
        if(!tipo.isLiteral()){
            var not = (Operand) tipos.get(0);
            var nome = not.getName();
            var registo = currentMethod.getVarTable().get(nome);
            int idx = registo.getVirtualReg();
            if (idx >= 0 && idx <= 3)
                code.append("iload_").append(idx).append(NL);
            else
                code.append("iload ").append(idx).append(NL);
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
        stackUp(1);

        code.append("iconst_1").append(NL);
        stackUp(1);

        code.append("ixor").append(NL);
        stackUp(-1);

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

        var className = ollirResult.getOllirClass().getClassName();
        code.append(".class ").append(className).append(NL).append(NL);

        // TODO: When you support 'extends', this must be updated
        var fullSuperClass = "java/lang/Object";

        code.append(".super ").append(fullSuperClass).append(NL);

        for (var field : classUnit.getFields()) {
            var modifier = field.getFieldAccessModifier() != AccessModifier.DEFAULT
                    ? field.getFieldAccessModifier().name().toLowerCase() + " "
                    : "public ";
            code.append(".field ")
                    .append(modifier)
                    .append(field.getFieldName())
                    .append(" ")
                    .append(types.getJasminType(field.getFieldType().toString()))
                    .append(NL);
        }

        var defaultConstructor = """
                ;default constructor
                .method public <init>()V
                    aload_0
                    invokespecial %s/<init>()V
                    return
                .end method
                """.formatted(fullSuperClass);
        code.append(defaultConstructor);

        for (var method : ollirResult.getOllirClass().getMethods()) {

            if (method.isConstructMethod()) {
                continue;
            }

            code.append(apply(method));
        }

        return code.toString();
    }


    private String generateMethod(Method method) {
        currentMethod = method;

        stack = 0;
        maxStack = 0;

        var code = new StringBuilder();

        var modifier = types.getModifier(method.getMethodAccessModifier());
        var methodName = method.getMethodName();
        var params = new StringBuilder();
        for(var param : method.getParams()){
            params.append(types.getJasminType(param.getType().toString()));
        }
        var returnType = types.getJasminType(method.getReturnType().toString());

        if (methodName.equals("main")) {
            modifier = "public static ";
            methodName = "main";
            params = new StringBuilder("[Ljava/lang/String;");
            returnType = "V";
        }

        code.append("\n.method ").append(modifier)
                .append(methodName)
                .append("(" + params + ")" + returnType).append(NL);


        int stackLimitPos = code.length();
        code.append(TAB).append(".limit stack PLACEHOLDER").append(NL);

        int maxLocal = currentMethod.getVarTable().values().stream()
                .mapToInt(var -> var.getVirtualReg())
                .max().orElse(0) + 1;
        code.append(TAB).append(".limit locals ").append(maxLocal).append(NL);

        for (var inst : method.getInstructions()) {
            for (var label : method.getLabels(inst)) {
                code.append(label).append(":").append(NL);
            }
            var instCode = StringLines.getLines(apply(inst)).stream()
                    .collect(Collectors.joining(NL + TAB, TAB, NL));
            code.append(instCode);
        }

        code.append(".end method\n");

        int placeholderIndex = code.indexOf("PLACEHOLDER");
        if (placeholderIndex != -1) {
            code.replace(placeholderIndex, placeholderIndex + "PLACEHOLDER".length(), Integer.toString(maxStack));
        }

        currentMethod = null;
        return code.toString();
    }

    private String generateAssign(AssignInstruction assign) {
        var code = new StringBuilder();

        if (assign.getRhs() instanceof BinaryOpInstruction binOp) {
            var opType = binOp.getOperation().getOpType();
            if ((opType == OperationType.ADD || opType == OperationType.SUB)
                    && assign.getDest() instanceof Operand dest
                    && binOp.getLeftOperand() instanceof Operand left
                    && left.getName().equals(dest.getName())
                    && binOp.getRightOperand() instanceof LiteralElement rightLit) {
                int idx = currentMethod.getVarTable().get(dest.getName()).getVirtualReg();
                int inc = Integer.parseInt(rightLit.getLiteral());
                if (opType == OperationType.SUB) inc = -inc;
                code.append("iinc ").append(idx).append(" ").append(inc).append(NL);

                return code.toString();
            }
        }

        code.append(apply(assign.getRhs()));

        var lhs = assign.getDest();

        if (!(lhs instanceof Operand)) {
            throw new NotImplementedException(lhs.getClass());
        }

        var operand = (Operand) lhs;

        var reg = currentMethod.getVarTable().get(operand.getName());

        var tipo = assign.getTypeOfAssign().toString();
        int idx = reg.getVirtualReg();
        if(tipo.equals("INT32") || tipo.equals("BOOLEAN")){
            if (idx >= 0 && idx <= 3)
                code.append("istore_").append(idx).append(NL);
            else
                code.append("istore ").append(idx).append(NL);
        }
        else{
            if (idx >= 0 && idx <= 3)
                code.append("astore_").append(idx).append(NL);
            else
                code.append("astore ").append(idx).append(NL);
        }

        stackUp(-1);

        return code.toString();
    }

    private String generateSingleOp(SingleOpInstruction singleOp) {
        return apply(singleOp.getSingleOperand());
    }

    private String generateLiteral(LiteralElement literal) {
        int n = Integer.parseInt(literal.getLiteral());
        String code;
        if (n == -1) code = "iconst_m1" + NL;
        else if (n >= 0 && n <= 5) code = "iconst_" + n + NL;
        else if (n >= Byte.MIN_VALUE && n <= Byte.MAX_VALUE) code = "bipush " + n + NL;
        else if (n >= Short.MIN_VALUE && n <= Short.MAX_VALUE) code = "sipush " + n + NL;
        else code = "ldc " + n + NL;
        stackUp(1);
        return code;
    }

    private String generateOperand(Operand operand) {
        var code = new StringBuilder();
        var reg = currentMethod.getVarTable().get(operand.getName());
        int idx = reg.getVirtualReg();
        var tipo = operand.getType().toString();
        switch (tipo) {
            case "INT32":
            case "BOOLEAN":
                if (idx >= 0 && idx <= 3)
                    code.append("iload_").append(idx).append(NL);
                else
                    code.append("iload ").append(idx).append(NL);
                break;
            default:
                if (idx >= 0 && idx <= 3)
                    code.append("aload_").append(idx).append(NL);
                else
                    code.append("aload ").append(idx).append(NL);
                break;
        }
        stackUp(1);
        return code.toString();
    }

    private String generateBinaryOp(BinaryOpInstruction binaryOp) {
        var code = new StringBuilder();

        var opType = binaryOp.getOperation().getOpType();
        if (binaryOp.getRightOperand() instanceof LiteralElement rightLit
                && rightLit.getLiteral().equals("0")) {
            code.append(apply(binaryOp.getLeftOperand()));
            switch (opType) {
                case LTH: code.append("iflt "); break;
                case GTE: code.append("ifge "); break;
                default: break;
            }
        } else {
            code.append(apply(binaryOp.getLeftOperand()));
            code.append(apply(binaryOp.getRightOperand()));
        }

        switch (binaryOp.getOperation().getOpType()) {
            case ADD:
                code.append("iadd").append(NL);
                stackUp(-1);
                break;
            case MUL:
                code.append("imul").append(NL);
                stackUp(-1);
                break;
            case DIV:
                code.append("idiv").append(NL);
                stackUp(-1);
                break;
            case SUB:
                code.append("isub").append(NL);
                stackUp(-1);
                break;
            case LTH:
                code.append(generateLTH(binaryOp, "lt"));
                stackUp(-1);
                break;
            case GTE:
                code.append(generateLTH(binaryOp, "ge"));
                stackUp(-1);
                break;
            default:
                throw new NotImplementedException(binaryOp.getOperation().getOpType());
        }

        return code.toString();
    }

    private String generateLTH(BinaryOpInstruction binaryOpInstruction, String cmp){
        var code = new StringBuilder();
        String myTrue = "cmp_true_" + (labelCounter++);
        String myContinue = "cmp_end_" + (labelCounter++);

        code.append("if_icmp").append(cmp).append(" ").append(myTrue).append(NL)
                .append("iconst_0").append(NL)
                .append("goto ").append(myContinue).append(NL)
                .append(myTrue).append(":").append(NL)
                .append("iconst_1").append(NL)
                .append(myContinue).append(":").append(NL);
        return code.toString();
    }

    private String generateReturn(ReturnInstruction returnInst) {
        var code = new StringBuilder();

        String tipo = returnInst.getReturnType().toString();
        if(tipo.equals("VOID")){
            code.append("return").append(NL);
        }
        else if (tipo.equals("BOOLEAN") || tipo.equals("INT32")){
            if (returnInst.getOperand().isPresent()) {
                code.append(apply(returnInst.getOperand().get()));
            }
            code.append("ireturn").append(NL);
            stackUp(-1);
        }
        else {
            if (returnInst.getOperand().isPresent()) {
                code.append(apply(returnInst.getOperand().get()));
            }
            code.append("areturn").append(NL);
            stackUp(-1);
        }
        return code.toString();
    }
}