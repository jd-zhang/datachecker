package com.klustron;

import net.sourceforge.argparse4j.inf.Namespace;

public class TDEngineV2ParserParam {

    private CDCParam cdcParam;
    private ConnectParam srcParam;
    private ConnectParam destParam;
    private TDEngineV2CheckParam checkParam;

    public TDEngineV2ParserParam(CDCParam cdcParam,
            ConnectParam srcParam,
            ConnectParam destParam,
            TDEngineV2CheckParam checkParam) {
        super();
        this.cdcParam = cdcParam;
        this.srcParam = srcParam;
        this.destParam = destParam;
        this.checkParam = checkParam;
    }

    public CDCParam getCdcParam() {
        return cdcParam;
    }
    public ConnectParam getSrcParam() {
        return srcParam;
    }
    public ConnectParam getDestParam() {
        return destParam;
    }
    public TDEngineV2CheckParam getCheckParam() {
        return checkParam;
    }

    public static TDEngineV2ParserParam fromNamespace(Namespace argmap) {
        return new TDEngineV2ParserParam(CDCParam.fromNamespace(argmap),
                                         ConnectParam.fromNamespace(argmap,"src"),
                                         ConnectParam.fromNamespace(argmap,"dest"),
                                         TDEngineV2CheckParam.fromNamespace(argmap));

    }
}
