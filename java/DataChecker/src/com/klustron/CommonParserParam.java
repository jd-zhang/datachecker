package com.klustron;

import net.sourceforge.argparse4j.inf.Namespace;

public class CommonParserParam {

    private CDCParam cdcParam;
    private ConnectParam srcParam;
    private ConnectParam destParam;
    private CommonCheckParam checkParam;

    public CommonParserParam(CDCParam cdcParam,
            ConnectParam srcParam,
            ConnectParam destParam,
            CommonCheckParam checkParam) {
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
    public CommonCheckParam getCheckParam() {
        return checkParam;
    }

    public static CommonParserParam fromNamespace(Namespace argmap) {
        return new CommonParserParam(CDCParam.fromNamespace(argmap),
                                         ConnectParam.fromNamespace(argmap,"src"),
                                         ConnectParam.fromNamespace(argmap,"dest"),
                                         CommonCheckParam.fromNamespace(argmap));
    }
}
