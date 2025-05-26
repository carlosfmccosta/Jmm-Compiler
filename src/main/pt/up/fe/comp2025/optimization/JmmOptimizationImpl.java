package pt.up.fe.comp2025.optimization;

import org.specs.comp.ollir.*;
import org.specs.comp.ollir.inst.*;
import pt.up.fe.comp.jmm.analysis.JmmSemanticsResult;
import pt.up.fe.comp.jmm.ast.JmmNode;
import pt.up.fe.comp.jmm.ast.JmmNodeImpl;
import pt.up.fe.comp.jmm.ollir.JmmOptimization;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.comp2025.CompilerConfig;

import java.util.*;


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

                System.out.println("WHILE 1");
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

        if (n == -1) {
            //use as many variables as in OLLIR representation
            mapVariablesDirectly(ollirClass);
        } else if (n == 0) {
            //use as few local variables as possible
            minimizeLocalVariables(ollirClass);
        } else if (n > 0) {
            //use at most <n> local variables
            allocateRegistersWithLimit(ollirClass, n);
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

    private void mapVariablesDirectly(ClassUnit ollirClass) {
        int i = 0;
        for (Method method : ollirClass.getMethods()) {
            for (Map.Entry<String, Descriptor> entry : method.getVarTable().entrySet()) {
                String varName = entry.getKey();
                Descriptor descriptor = entry.getValue();

                descriptor.setVirtualReg(i);
                System.out.println("DEBUG: Variável" + varName + " -> register" + i);
                i++;
            }
        }
    }

    private void minimizeLocalVariables(ClassUnit ollirClass) {

        ollirClass.buildCFGs();

        for (Method method : ollirClass.getMethods()) {
            optimizeMethod(method);
        }
    }

    private void allocateRegistersWithLimit(ClassUnit ollirClass, int n) {
        ollirClass.buildCFGs();

        for (Method method : ollirClass.getMethods()) {
            var instructions = method.getInstructions();
            int numInstructions = instructions.size();

            Set<String>[] in = new Set[numInstructions];
            Set<String>[] out = new Set[numInstructions];
            Set<String>[] def = new Set[numInstructions];
            Set<String>[] use = new Set[numInstructions];

            livenessAnalysis(method, numInstructions, in, out, def, use);

            int[] minRequired = new int[1];
            boolean ok = buildInterferenceGraph(method, in, out, def, use, numInstructions, n, minRequired);
            if (!ok) {
                throw new RuntimeException("ERROR: Not enough registers (" + n + ") for method '" + method.getMethodName() +
                        "'. Minimum required: " + minRequired[0]);
            }
        }
    }





    private void optimizeMethod(Method method) {
        var instructions = method.getInstructions();
        int numInstructions = instructions.size();

        // criar sets IN, OUT, DEF e USE
        Set<String>[] in = new Set[numInstructions];
        Set<String>[] out = new Set[numInstructions];
        Set<String>[] def = new Set[numInstructions];
        Set<String>[] use = new Set[numInstructions];

        livenessAnalysis(method, numInstructions, in, out, def, use);

        int[] minRequired = new int[1];
        buildInterferenceGraph(method, in, out, def, use, numInstructions, Integer.MAX_VALUE, minRequired);
        // graph colouring is called at the end of buildInterferenceGraph
    }




    private void livenessAnalysis(Method method, int numInstructions, Set<String>[] in, Set<String>[] out, Set<String>[] def, Set<String>[] use) {

        //iterar sobre todas as instruçoes
        for (int i = 0; i < numInstructions; i++) {
            in[i] = new TreeSet<>();
            out[i] = new TreeSet<>();

            Set<String> def_i = new TreeSet<>();
            Set<String> use_i = new TreeSet<>();

            var instr = method.getInstr(i);

            //AssignInstruction
            if (instr instanceof AssignInstruction assignInstruction) {

                def_i.add(((Operand) assignInstruction.getDest()).getName());

                for (var operand : assignInstruction.getRhs().getChildren()) {
                    if (operand instanceof Operand op && !op.isLiteral()) {
                        use_i.add(op.getName());
                    }
                }
            // GetFieldInstruction
            } else if (instr instanceof GetFieldInstruction getFieldInstruction) {

                def_i.add(getFieldInstruction.getField().getName());

                var obj = getFieldInstruction.getObject();
                if (obj instanceof Operand op && !op.isLiteral()) {
                    use_i.add(op.getName());
                }
            // PutFieldInstruction
            } else if (instr instanceof PutFieldInstruction putFieldInstruction) {

                def_i.add(putFieldInstruction.getField().getName());

                var obj = putFieldInstruction.getObject();
                var value = putFieldInstruction.getValue();
                if (obj instanceof Operand op && !op.isLiteral()) {
                    use_i.add(op.getName());
                }
                if (value instanceof Operand op && !op.isLiteral()) {
                    use_i.add(op.getName());
                }

            } else {
                for (var operand : instr.getChildren()) {
                    if (operand instanceof Operand op && !op.isLiteral()) {
                        use_i.add(op.getName());
                    }
                }
            }

            def[i] = def_i;
            use[i] = use_i;
        }

        boolean changes;
        do {
            System.out.println("WHILE 2");

            changes = false;
            for (int i = 0; i < numInstructions; i++) {
                Set<String> newIn = new TreeSet<>(use[i]);
                Set<String> outMinusDef = new TreeSet<>(out[i]);
                outMinusDef.removeAll(def[i]);
                newIn.addAll(outMinusDef);

                Set<String> newOut = new TreeSet<>();
                var instr = method.getInstr(i);
                for (var successor : instr.getSuccessors()) {
                    int id = successor.getId() - 1;
                    if (id >= numInstructions || id < 0) continue;
                    newOut.addAll(in[id]);
                }

                if (!newIn.equals(in[i]) || !newOut.equals(out[i])) {
                    changes = true;
                }
                in[i] = newIn;
                out[i] = newOut;
            }
        } while (changes); //repetir enquanto houver mudanças
    }


    private boolean buildInterferenceGraph(
            Method method,
            Set<String>[] in,
            Set<String>[] out,
            Set<String>[] def,
            Set<String>[] use,
            int numInstructions,
            int regLimit,
            int[] minRequired
    ) {
        int registers = 1 + method.getParams().size();
        // Make a copy so we don't modify the original varTable key set
        Set<String> nodes = new HashSet<>(method.getVarTable().keySet());
        nodes.remove("this");
        for (var param : method.getParams()) {
            nodes.remove(((Operand) param).getName());
        }

        HashMap<String, Integer> colours = new HashMap<>();
        for (var key : nodes) {
            colours.put(key, -1);
        }

        HashMap<String, Set<String>> edges = new HashMap<>();
        HashMap<String, Set<String>> persistent = new HashMap<>();
        for (var node : nodes) {
            edges.put(node, new TreeSet<>());
            persistent.put(node, new TreeSet<>());
        }

        for (int i = 0; i < numInstructions; i++) {
            TreeSet<String> defOutUnion = new TreeSet<>(def[i]);
            defOutUnion.addAll(out[i]);
            for (var a : defOutUnion) {
                for (var b : defOutUnion) {
                    if (a.equals(b)) continue;
                    edges.get(a).add(b);
                    edges.get(b).add(a);
                    persistent.get(a).add(b);
                    persistent.get(b).add(a);
                }
            }
        }

        return graphColouring(method, nodes, edges, persistent, registers, colours, regLimit, minRequired);
    }


    private boolean graphColouring(Method method, Set<String> nodes, HashMap<String, Set<String>> edges, HashMap<String, Set<String>> persistent, int registers, HashMap<String, Integer> colours, int regLimit, int[] minRequired) {
        Stack<String> variables = new Stack<>();
        Set<String> nodesCopy = new HashSet<>(nodes);
        HashMap<String, Set<String>> edgesCopy = new HashMap<>();
        for (var entry : edges.entrySet()) {
            edgesCopy.put(entry.getKey(), new HashSet<>(entry.getValue()));
        }

        boolean possible = true;
        int maxDegree = 0;
        while (!nodesCopy.isEmpty()) {

            System.out.println("WHILE 3");

            boolean found = false;
            String toRemove = null;
            for (var node : nodesCopy) {
                int degree = edgesCopy.get(node).size();
                if (degree < regLimit) {
                    found = true;
                    toRemove = node;
                    break;
                }
                maxDegree = Math.max(maxDegree, degree + 1);
            }
            if (!found) {
                possible = false;
                break;
            }
            variables.push(toRemove);
            nodesCopy.remove(toRemove);
            for (var neighbors : edgesCopy.values()) {
                neighbors.remove(toRemove);
            }
        }

        if (!possible) {
            minRequired[0] = maxDegree;
            return false;
        }

        edges = persistent;

        while (!variables.isEmpty()) {

            System.out.println("WHILE 4");

            String colour = variables.pop();
            int paint = registers;
            TreeSet<Integer> used = new TreeSet<>();
            for (var neigh : edges.get(colour)) {
                int c = colours.get(neigh);
                if (c != -1) used.add(c);
            }
            while (used.contains(paint)) paint++;
            colours.put(colour, paint);
        }

        var varTable = method.getVarTable();
        for (var colour : colours.keySet()) {
            varTable.put(colour, new Descriptor(colours.get(colour)));
        }
        return true;
    }


    private boolean setEquals(Set<?> a, Set<?> b) {
        if (a.size() != b.size()) return false;
        for (var v : a) {
            if (!b.contains(v)) return false;
        }
        return true;
    }
}
