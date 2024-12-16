import requests
from util import * 
import re
import inspect
import sys
import asyncio

def test1(url):
    r = requests.get(url)
    print(r.status_code)
    print(r.url)
    print(r.text)
    print(r.headers)
    print(r.encoding)
    print(r.ok)
    print(r.reason)
    print(r.request)

def test2(url):
    reqobj = {
        "version": "1.0",
        "job_id": "",
        "job_type": "get_leader",
        "timestamp": str(getTime()),
        "user_name": "test"
            }
    r = postRequests(url, json.dumps(reqobj))
    print(r.text)
    repobj = r.json()
    print(repobj['attachment']['ipPort'])
    # should be 'Done' if no error
    print(repobj['status'])
    # 0 means ok.
    print(repobj['error_code']) 
    # should be Ok if no error
    print(repobj['error_info'])
    # 200 is ok
    print(r.status_code)
    print(r.url)
    # True means ok
    print(r.ok)

def test3():
    urls="192.168.0.136:18002"
    #urls="192.168.0.136:18009"
    worker = getCDCPrimary(urls)
    if worker is None:
        print("Error or primary not found")
    else:
        print("primary: " + worker)

def test3b():
    urls="192.168.0.136:18002"
    worker = getCDCPrimary(urls)
    print("primary: " + worker)

def test4():
    conn = getMySQLConn("192.168.0.16", 3306, "cdcuser", "cdcpasswd", "cdcdb")
    if conn is None:
        print("can not connect to database")
        return
    cols = getColNames(conn, "t1")
    if cols is None:
        print("can not get columns")
        return
    colist =",".join(cols)
    print(",".join(cols))
    csr = conn.cursor()
    f = open('resultf', 'w')
    csr.execute("select %s from t1 order by %s" % (colist, colist))
    rows = csr.fetchall()
    for row in rows:
        print('[%s]->%s' % (colist, row), file=f)
    csr.close()
    f.close()
    conn.close()

def test5():
    conn = getMySQLConn("192.168.0.16", 3306, "cdcuser", "cdcpasswd", "cdcdb")
    if conn is None:
        print("can not connect to database")
        return
    cols = getColNames(conn, "t1")
    if cols is None:
        print("can not get columns")
        return
    colist =",".join(cols)
    ret = dumpTableToFile(conn, "t1", colist, "resultf")
    if ret:
        print("dump ok")
    else:
        print("dump fail")
    conn.close()

def test6():
    conn1 = getMySQLConn("192.168.0.16", 3306, "cdcuser", "cdcpasswd", "cdcdb")
    if conn1 is None:
        print("fail to connect database 1")
        return
    conn2 = getMySQLConn("192.168.0.110", 47002, "abc", "abc", "cdcdb")
    if conn2 is None:
        print("fail to connect database 1")
        return
    ret = compareTable(conn1, conn2, "t1")
    if ret:
        print("compare done")
    else:
        print("fail to compare")
    conn1.close()
    conn2.close()

def test7():
    conn = getMySQLConn("192.168.0.16", 3306, "cdcuser", "cdcpasswd", "cdcdb")
    cols = getTableNames(conn)
    print(str(cols))
    conn.close()

def test8():
    conn1 = getMySQLConn("192.168.0.16", 3306, "cdcuser", "cdcpasswd", "cdcdb")
    conn2 = getMySQLConn("192.168.0.110", 47002, "abc", "abc", "cdcdb")
    cur1 = conn1.cursor()
    cur2 = conn2.cursor()
    gtid1 = getMySQLGTID(cur1)
    print("mysql gtid:%s" % gtid1)
    gtids2 = getKlustronGTIDs(cur2)
    strs = []
    for idp in gtids2:
        strs.append("@".join(idp))
    gtids2 = ";".join(strs)
    print("klustron gtids:%s" % str(gtids2))
    cur1.close()
    cur2.close()
    conn1.close()
    conn2.close()

def test9(jobname, maddr, dumptables, cdcaddr):
    worker = getCDCPrimary(cdcaddr)
    ret = cdcStopDumpJob(worker, maddr, jobname, dumptables, True)
    print("stop dump job at %s : %s" % (str(time.ctime()), str(ret)))
    waitForStopDump(worker, maddr, jobname, dumptables, True)
    time.sleep(50)
    conn1 = getMySQLConn("192.168.0.16", 3306, "cdcuser", "cdcpasswd", "cdcdb")
    conn2 = getMySQLConn("192.168.0.110", 47002, "abc", "abc", "cdcdb")
    csr1 = conn1.cursor()
    csr2 = conn2.cursor()
    gtid1 = getMySQLGTID(csr1)
    gtidpos1 = "-1@%s" % gtid1
    print("gtidpos1:"+gtidpos1)
    ret = cdcStopGtidsPos(worker, maddr, jobname, dumptables, gtidpos1, True)
    print("stop gtids pos at %s : %s" % (str(time.ctime()), str(ret)))
    waitForGTIDPos(worker, maddr, jobname, dumptables, True)
    ret = cdcStartDispatchWrite(worker, maddr, jobname, dumptables, True)
    print("start dispatch write at %s : %s" % (str(time.ctime()), str(ret)))
    tbs=getTableNamesCursor(csr1)
    for tb in tbs:
        reobj = re.match(dumptables, '%s.%s' % ("cdcdb", tb))
        if reobj is not None:
            print('checking table %s' % tb)
            cols = getColNamesCursor(csr1,  tb)
            colist=",".join(cols)
            compareTableCursor(csr1, csr2, tb, colist)
    csr1.close()
    csr2.close()
    conn1.close()
    conn2.close()

def test10():
    print(__name__)
    current_frame = inspect.currentframe()
    print(inspect.getouterframes(current_frame)[1][3])
    print(inspect.getouterframes(inspect.currentframe())[1][3])
    print(sys._getframe().f_code.co_name)

def test11():
    conn1 = getMySQLConn("192.168.0.16", 3306, "cdcuser", "cdcpasswd", "testdb")
    csr1 = conn1.cursor()
    for idx in range(1,10):
        tbname = "t%d" % idx
        print("check %s" % tbname)
        pris = getMySQLPrimaryKeysCursor(csr1, tbname)
        print("primary keys: %s" % (",".join(pris)))
        uniqs = getMySQLUniqueKeysCursor(csr1, tbname)
        print("unique keys: %s" % (",".join(uniqs)))
    csr1.close()
    conn1.close()

def test12():
    conn2 = getMySQLConn("192.168.0.111", 47002, "abc", "abc", "public")
    minfo = getClusterMetaSummary(conn2)
    print("minfo:" + str(minfo))
    mnodes = getClusterMetaNodes(conn2)
    print("mnodes:" + str(mnodes))
    mnode = mnodes[0]
    dnodes = getClusterShardNodes(conn2)
    print("data nodes:" + str(dnodes))
    metaconn = getMySQLConn(mnode['hostaddr'], mnode['port'], mnode['user_name'], mnode['passwd'], 'kunlun_metadata_db')
    conn2.close()

async def test13sub(v):
    print("value in test13sub: %s" % v)
    return v

async def test13async():
    vs = await asyncio.gather(test13sub('sub1'), test13sub('sub2'))
    return vs

def test13():
    loop = asyncio.get_event_loop()
    vs = loop.run_until_complete(test13async())
    print("vs:"+str(vs))

if __name__ == '__main__':
    #test2("http://192.168.0.110:58005/kunlun_cdc")
    #test2("http://192.168.0.136:18002/kunlun_cdc")
    #test3()
    #test3b()
    #test4()
    #test5()
    #test6()
    #test7()
    #test8()
    jobname="mysql"
    maddr="192.168.0.16:3306"
    dumptables="cdcdb.*"
    cdcaddr="192.168.0.136:18002"
    #test9(jobname, maddr, dumptables, cdcaddr)
    #test10()
    #test11()
    #test12()
    test13()
    

