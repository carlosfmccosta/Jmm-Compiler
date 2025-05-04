package pt.up.fe.comp2025.optimization;

import org.specs.comp.ollir.Descriptor;
import org.specs.comp.ollir.Method;
import pt.up.fe.comp.jmm.analysis.JmmSemanticsResult;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ast.JmmNodeImpl;
import pt.up.fe.comp.jmm.ollir.JmmOptimization;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.comp2025.CompilerConfig;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

public class JmmOptimizationImpl implements JmmOptimization {

    @Override
    public OllirResult toOllir(JmmSemanticsResult semanticsResult) {

        // Create visitor that will generate the OLLIR code
        var visitor = new OllirGeneratorVisitor(semanticsResult.getSymbolTable());

        // Visit the AST and obtain OLLIR code
        var ollirCode = visitor.visit(semanticsResult.getRootNode());

        //System.out.println("\nOLLIR:\n\n" + ollirCode);

        return new OllirResult(semanticsResult, ollirCode, Collections.emptyList());
    }

    @Override
    public JmmSemanticsResult optimize(JmmSemanticsResult semanticsResult) {
        
        if (CompilerConfig.getOptimize(semanticsResult.getConfig())){

            // Flag que indica se houve alguma mudança
            boolean changes;

            do {
                changes = false;

                // aplicar constant propagation
                boolean propagationChanges = constantPropagation(semanticsResult);
                changes = changes || propagationChanges; //true se houve mudanças na constant propagation

                // aplicar constant folding
                boolean foldingChanges = constantFolding(semanticsResult);
                changes = changes || foldingChanges; //true se houve mudanças na constant folding


            } while (changes); // enquanto houver mudanças, continuar a otimização

        }

        return semanticsResult;
    }

    @Override
    public OllirResult optimize(OllirResult ollirResult) {
        var ollirClass = ollirResult.getOllirClass();
        Map<String, String> config = ollirResult.getConfig();

        int n = CompilerConfig.getRegisterAllocation(config);

        for (var method : ollirClass.getMethods()) {
            if (n == -1) {
                //use as many variables as in OLLIR representation
                mapVariablesDirectly(method);
            } else if (n == 0) {
                //use as few local variables as possible
                minimizeLocalVariables(method);
            } else if (n > 0) {
                //use at most <n> local variables
                allocateRegistersWithLimit(method, n);
            }
        }

        return ollirResult;
    }




    //SEMANTICS OPTIMIZATION:

    //Constant Propagation
    private boolean constantPropagation(JmmSemanticsResult semanticsResult) {
        JmmNode rootNode = semanticsResult.getRootNode();
        Map<String, String> constants = new HashMap<>(); //maps variable names to their constant values
        return propagateNodeConstants(rootNode, constants);
    }

    private boolean propagateNodeConstants(JmmNode node, Map<String, String> constants) {
        System.out.println("DEBUG: Constants map: " + constants);
        System.out.println("DEBUG: Visiting node: " + node);
        System.out.println("DEBUG: Current AST:");
        System.out.println(node.toTree());
        
        boolean changes = false;

        //Em caso de node ser um assignment
        //Adicionar o valor da variável (se for uma constante) ao mapa de constantes
        if (node.getKind().equals("Assignment")) {
            JmmNode varNode = node.getChild(0);
            JmmNode valueNode = node.getChild(1);

            if (varNode.getKind().equals("VarRefExpr")) {
                String varName = varNode.get("name");

                if (valueNode.getKind().equals("IntegerLiteral") || valueNode.getKind().equals("BooleanLiteral")) {
                    String value = valueNode.get("value");
                    constants.put(varName, value);
                } else {
                    constants.remove(varName); // remover variável se não for constante
                }
            }
        }

        //Caso node seja uma variável
        //Substituir o valor da variável pelo valor constante
        if (
            node.getKind().equals("VarRefExpr") && //node é um id
            !(node.getParent().getKind().equals("Assignment") && node.getParent().getChild(0).equals(node)) //mas não é a parte esquerda de um assignment
        ) {
            String varName = node.get("name");
            if (constants.containsKey(varName)) {
                String constantValue = constants.get(varName);
                if (!node.get("name").equals(constantValue)) {
                    JmmNode newNode;
                    if (constantValue.equals("true") || constantValue.equals("false")) {
                        newNode = new JmmNodeImpl(Collections.singletonList("BooleanLiteral"));
                    } else {
                        newNode = new JmmNodeImpl(Collections.singletonList("IntegerLiteral"));
                    }
                    newNode.put("value", constantValue);
                    node.replace(newNode);
                    changes = true;
                }
            }
        }

        // Ciclos While requerem cuidado especial
        if (node.getKind().equals("While")) {


            //processar body
            JmmNode bodyNode = node.getChild(1);
            Map<String, String> bodyConstants = new HashMap<>(constants);
            boolean bodyChanges = propagateNodeConstants(bodyNode, bodyConstants);

            //comparar constantes antes e depois do loop
            for (String var : constants.keySet()) {     //por cada constante
                if (!bodyConstants.containsKey(var) || //se constante não estiver no body (por ter sido removida)
                    !bodyConstants.get(var).equals(constants.get(var))) { //ou for diferente da constante do body
                    constants.remove(var); //constantes mudadas no body são removidas
                }
            }

            changes = changes || bodyChanges;

            //processar condição só depois de processar o body,
            //para garantir que constantes alteradas no loop
            //não são substituídas na condição
            JmmNode conditionNode = node.getChild(0);
            changes = propagateNodeConstants(conditionNode, constants) || changes;
        }


        //Recursão para os filhos do nó
        for (JmmNode child : node.getChildren()) {
            changes = propagateNodeConstants(child, constants) || changes; //se houver mudanças nos filhos, atualizar a flag
        }

        return changes;

    }

    

    //Constant Folding
    private boolean constantFolding(JmmSemanticsResult semanticsResult) {
        JmmNode rootNode = semanticsResult.getRootNode();
        return foldNodeConstants(rootNode);
    }
    
    private boolean foldNodeConstants(JmmNode node) {
        boolean changes = false;

        var kind = node.getKind();
    
        // Binary op (+, -, *, /)
        if (kind.equals("BinaryOp")) {
            JmmNode left = node.getChild(0);
            JmmNode right = node.getChild(1);
    
            //verificar se ambos os membros são constantes
            if (left.getKind().equals("IntegerLiteral") && right.getKind().equals("IntegerLiteral")) {
                int leftValue = Integer.parseInt(left.get("value"));
                int rightValue = Integer.parseInt(right.get("value"));
                int result = 0;

                switch (node.get("op")) {
                    case "+":
                        result = leftValue + rightValue;
                        break;
                    case "-":
                        result = leftValue - rightValue;
                        break;
                    case "*":
                        result = leftValue * rightValue;
                        break;
                    case "/":
                        if (rightValue != 0) {
                            result = leftValue / rightValue;
                        }
                        break;
                    default:
                        break;
                }
    
                // substituir node atual com um novo node IntegerLiteral
                var newNode = new JmmNodeImpl(Collections.singletonList("IntegerLiteral"));
                newNode.put("value", String.valueOf(result));
                node.replace(newNode);
                changes = true;
            }
        }

        // Negation (!)
        if (kind.equals("Negation")) {
            JmmNode child = node.getChild(0);
    
            //verificar se é uma constante
            if (child.getKind().equals("BooleanLiteral")) {
                boolean value = !(Boolean.parseBoolean(child.get("value")));

                // substituir node atual com um novo node booleanLiteral
                var newNode = new JmmNodeImpl(Collections.singletonList("BooleanLiteral"));
                newNode.put("value", String.valueOf(value));
                node.replace(newNode);
                changes = true;
            }
        }


        if (kind.equals("Less")) {
            JmmNode left = node.getChild(0);
            JmmNode right = node.getChild(1);
    
            //verificar se ambos os membros são constantes
            if (left.getKind().equals("IntegerLiteral") && right.getKind().equals("IntegerLiteral")) {
                int leftValue = Integer.parseInt(left.get("value"));
                int rightValue = Integer.parseInt(right.get("value"));
                boolean value = (leftValue < rightValue);

                // substituir node atual com um novo node booleanLiteral
                var newNode = new JmmNodeImpl(Collections.singletonList("BooleanLiteral"));
                newNode.put("value", String.valueOf(value));
                node.replace(newNode);
                changes = true;
            }
        }


        if (kind.equals("And")) {
            JmmNode left = node.getChild(0);
            JmmNode right = node.getChild(1);
    
            //verificar se ambos os membros são constantes
            if (left.getKind().equals("BooleanLiteral") && right.getKind().equals("BooleanLiteral")) {
                boolean leftValue = Boolean.parseBoolean(left.get("value"));
                boolean rightValue = Boolean.parseBoolean(right.get("value"));
                boolean value = (leftValue && rightValue);

                // substituir node atual com um novo node booleanLiteral
                var newNode = new JmmNodeImpl(Collections.singletonList("BooleanLiteral"));
                newNode.put("value", String.valueOf(value));
                node.replace(newNode);
                changes = true;
            }
        }

        
    
        // Recursively process child nodes
        for (JmmNode child : node.getChildren()) {
            changes = foldNodeConstants(child) || changes;
        }
    
        return changes;
    }







    //REGISTER ALLOCATION:

    private void mapVariablesDirectly(Method method) {
        Map<String, Descriptor> varTable = method.getVarTable(); //variáveis do method
        int index = 0;  //variavel local jvm (index 0: primeira variavel)

        System.out.println("Mapping para método: " + method.getMethodName());
        for (String varName : varTable.keySet()) {
            varTable.get(varName).setVirtualReg(index); //associa variavel ao register
            System.out.println(varName + ": variável local JVM" + index);
            index++;
        }
    }

    private void minimizeLocalVariables(Method method) {

    }

    private void allocateRegistersWithLimit(Method method, int n) {

    }


}
