package pt.up.fe.comp2025.optimization;

import pt.up.fe.comp.jmm.analysis.JmmSemanticsResult;
import pt.up.fe.comp.jmm.ollir.JmmOptimization;
import pt.up.fe.comp.jmm.ollir.OllirResult;
import pt.up.fe.comp2025.CompilerConfig;
import pt.up.fe.comp2025.ConfigOptions;

import java.util.Collections;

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

        //TODO: Do your OLLIR-based optimizations here

        return ollirResult;
    }



    //TODO: IMPLEMENTAR AS FUNÇÕES SEGUINTES

    //Constant Propagation
    private boolean constantPropagation(JmmSemanticsResult semanticsResult) {
        return false; //Placeholder
    }

    //Constant Folding
    private boolean constantFolding(JmmSemanticsResult semanticsResult) {
        return false; //placeholder
    }


}
