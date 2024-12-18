#! /usr/bin/env python

import sys
import argparse
import re
import threading
import asyncio
from concurrent.futures import ThreadPoolExecutor

from util import *

# check the state of the cdc job first:
# if the error_code is not 0 and error_info is not Ok, keep retrying.
# if both dump_state and dispatch_state is running, start from stop_dump_job
# if dump_state is 'stop by manual', and dispatch state is running, start from getting GTIDs and cdcStopGtidsPos
# if dump_state is running and dispatch state is 'stop by manual', first startDispatchWrite, then sleep, and then start from stop_dump_job.
# the case of dump_state=='stop by manual' and dispatch_sate=='stop by manual' does not exist?

def setAndDisplayParams(job_params, srcparams, destparams, check_params):
    if check_params['alldebug']:
        check_params['cdcdebug'] = True
        check_params['checkdebug'] = True
    if check_params['checkdebug']:
        print("check with cdc")
        print("from %s to %s" % (check_params['src'], check_params['dest']))
        print("job_params:\n%s" % str(job_params))
        print("check_params:\n%s" % str(check_params))
        print("src: %s, params:\n%s" % (check_params['src'], str(srcparams)))
        print("dest: %s, params:\n%s" % (check_params['dest'], str(destparams)))

def checkProcess(job_params, srcparams, destparams, check_params):
    setAndDisplayParams(job_params, srcparams, destparams, check_params)
    conn1 = getMySQLConnUsingParams(srcparams)
    if conn1 is None:
        print('can not connect to source database')
        return False
    csr1 = conn1.cursor()
    tbs=getTableNamesCursor(csr1)
    csr1.close()
    conn1.close()
    if tbs is None:
        print('can not get table list')
        return False
    else:
        print("found tables:%s" % str(tbs))
    dump_tables = job_params['dump_tables']
    srcdb = srcparams['db']
    if check_params['src'] == 'proxysql':
        job_params['shardid'] = getProxySQLShardId(job_params['metadbs'], job_params['job_name'], check_params['checkdebug'])
    i = 1
    tasks = []
    executor = ThreadPoolExecutor(max_workers = check_params['thread'])
    for tb in tbs:
        if tb == 'kunlun_cdc_dump_state':
            continue
        reobj = re.match(dump_tables, '%s.%s' % (srcdb, tb))
        if reobj is not None:
            prearg = getCompareThread(job_params, srcparams, destparams, check_params, tb)
            #print('checking table %s in thread %d' % (tb, i))
            info = 'checking table %s in thread %d' % (tb, i)
            #print(info)
            curt = executor.submit(compareFunc, *prearg, check_params['src'], tb, check_params['useasync'], check_params['checkdebug'], info)
            tasks.append(curt)
            i = i + 1
    for task in tasks:
        task.result()
    executor.shutdown()

def getCompareThread(job_params, srcparams, destparams, check_params, tb):
    dump_stop_str = 'stop by manual'
    dispatch_stop_str = 'stop by manual'
    cdcdebug = check_params['cdcdebug']
    debug = check_params['checkdebug']
    src = check_params['src']
    dest = check_params['dest']
    worker = getCDCPrimary(job_params['cdc'], cdcdebug)
    if worker is None:
        print("No primary for cdc nodes, quit")
        return None
    r = cdcGetJobState(worker, job_params['metadbs'],
            job_params['job_name'], job_params['dump_tables'], cdcdebug)
    if r is None or r['error_code'] != '0':
        print('cdcGetJobState error!')
        return False
    dump_st0 = r['stateobj']['dump_state']
    dispatch_st0 = r['stateobj']['dispatch_state']
    # make it run if dispatch write is stopped.
    if dispatch_st0 == dispatch_stop_str:
        ret = cdcStartDispatchWrite(worker, job_params['metadbs'],
            job_params['job_name'], job_params['dump_tables'],  cdcdebug)
        if debug:
            print("start dispatch write at %s : %s" % (str(time.ctime()), str(ret)))
        time.sleep(20)
    # stop dump if it is running
    if dump_st0 != dump_stop_str:
        if debug:
            print("stop dump job")
        ret = cdcStopDumpJob(worker, job_params['metadbs'],
            job_params['job_name'], job_params['dump_tables'], cdcdebug)
        if debug:
            print("stop dump job at %s : %s" % (str(time.ctime()), str(ret)))
    # always stop 20 for seconds, during debug mode.
    #if debug:
    #    time.sleep(20)
    #else:
    #    time.sleep(5)
    if debug:
        print("wait for dump job to stop ...")
    waitForStopDump(worker, job_params['metadbs'],
            job_params['job_name'], job_params['dump_tables'], cdcdebug)
    #if debug:
    #    sec=50
    #    print("sleep %d seconds: " % sec)
    #    i=0
    #    while i < sec:
    #        time.sleep(1)
    #        i+=1
    #        print(i, end=' ', flush=True)
    #    print("")
    #else:
    #    time.sleep(10)
    conn1 = getMySQLConnUsingParams(srcparams)
    if conn1 is None:
        print('can not connect to source database')
        return False
    csr1 = conn1.cursor()
    if src == 'mysql' or src == 'proxysql':
        gtid = getMySQLGTID(csr1)
        if gtid is None:
            print('can not get source gtid')
            return False
        if src == 'mysql':
            gtidpos = "-1@%s" % gtid
        elif src == 'proxysql':
            sid = job_params['shardid']
            if sid is None:
                print('can not get proxysql shard id')
                return False
            gtidpos = "%d@%s" % (sid, gtid)
    elif src == 'klustron':
        gtids = getKlustronGTIDs(csr1)
        if gtids is None:
            print('can not get source gtids')
            return False
        strs = []
        for idp in gtids:
            strs.append("@".join(idp))
        gtidpos = ";".join(strs)
    else:
        pass
    if debug:
        print("gtidpos:"+gtidpos)
        print("stop gtids pos")
    ret = cdcStopGtidsPos(worker, job_params['metadbs'],
            job_params['job_name'], job_params['dump_tables'],  gtidpos, cdcdebug)
    if debug:
        print("set stop gtids pos at %s : %s" % (str(time.ctime()), str(ret)))
        print("wait for dispatch write job to stop ...")
    waitForGTIDPos(worker, job_params['metadbs'],
            job_params['job_name'], job_params['dump_tables'], cdcdebug)
    conn2 = getMySQLConnUsingParams(destparams)
    if conn2 is None:
        print('can not connect to dest database')
        return False
    csr2 = conn2.cursor()
    if dest == 'klustron':
        csr2.execute("set transaction_isolation='repeatable read'")
        csr2.execute('start transaction with snapshot')
    elif dest == 'mysql' or dest == 'proxysql':
        csr2.execute("set transaction_isolation='REPEATABLE-READ'")
        csr2.execute('start transaction with consistent snapshot')
    else:
        pass
    if debug:
        print("start dispatch write job")
    ret = cdcStartDispatchWrite(worker, job_params['metadbs'],
            job_params['job_name'], job_params['dump_tables'],  cdcdebug)
    if debug:
        print("start dispatch write at %s : %s" % (str(time.ctime()), str(ret)))
    #thr = CompareThread(conn1, csr1, conn2, csr2, src, tb, useasync, debug)
    #return thr
    return (conn1, csr1, conn2, csr2)

def compareFunc(conn1, csr1, conn2, csr2, src, tb, useasync, debug, info):
    if useasync:
        loop = asyncio.get_event_loop()
        if loop is None:
            loop = asyncio.new_event_loop()
            asyncio.set_event_loop(loop)
    if debug:
        print(info)
    ret = doCompareTable(csr1, csr2, src, tb, useasync, debug)
    if useasync:
        new_loop.close()
    closeCursor(csr1)
    closeCursor(csr2)
    closeConnection(conn1)
    closeConnection(conn2)
    return ret

class CompareThread(threading.Thread):
    def __init__(self, conn1, csr1, conn2, csr2, src, tb, useasync, debug):
        threading.Thread.__init__(self)
        self.conn1 = conn1
        self.csr1 = csr1
        self.conn2 = conn2
        self.csr2 = csr2
        self.src = src
        self.tb = tb
        self.useasync = useasync
        self.debug = debug
    def run(self):
        if self.useasync:
            new_loop = asyncio.new_event_loop()
            asyncio.set_event_loop(new_loop)
        doCompareTable(self.csr1, self.csr2, self.src, self.tb, self.useasync, self.debug)
        if self.useasync:
            new_loop.close()
        closeCursor(self.csr1)
        closeCursor(self.csr2)
        closeConnection(self.conn1)
        closeConnection(self.conn2)

def checkProcessNoCDC(job_params, srcparams, destparams, check_params):
    setAndDisplayParams(job_params, srcparams, destparams, check_params)
    debug = check_params['checkdebug']
    src = check_params['src']
    useasync = check_params['useasync']
    conn1 = getMySQLConnUsingParams(srcparams)
    if conn1 is None:
        print('can not connect to source database')
        return False
    csr1 = conn1.cursor()
    tbs=getTableNamesCursor(csr1)
    csr1.close()
    conn1.close()
    if tbs is None:
        print('can not get table list')
        return False
    else:
        print("found tables:%s" % str(tbs))
    i = 1
    tasks = []
    executor = ThreadPoolExecutor(max_workers = check_params['thread'])
    dump_tables = job_params['dump_tables']
    srcdb = srcparams['db']
    for tb in tbs:
        if tb == 'kunlun_cdc_dump_state':
            continue
        reobj = re.match(dump_tables, '%s.%s' % (srcdb, tb))
        if reobj is not None:
            info = 'checking table %s in thread %d' % (tb, i)
            executor.submit(compareFuncNoCDC, srcparams, destparams, debug, src, tb, useasync, info)
            i = i + 1
    for task in tasks:
        task.result()
    executor.shutdown()
    #runThreads(thrs, debug, check_params['thread'], 1)

def compareFuncNoCDC(srcparams, destparams, debug, src, tb, useasync, info):
        if useasync:
            new_loop = asyncio.new_event_loop()
            asyncio.set_event_loop(new_loop)
        conn1 = getMySQLConnUsingParams(srcparams)
        csr1 = conn1.cursor()
        conn2 = getMySQLConnUsingParams(destparams)
        csr2 = conn2.cursor()
        if debug:
            print(info)
        doCompareTable(csr1, csr2, src, tb, useasync, debug)
        if useasync:
            new_loop.close()
        closeCursor(csr1)
        closeCursor(csr2)
        closeConnection(conn1)
        closeConnection(conn2)

class CompareThreadNoCDC(threading.Thread):
    def __init__(self, srcparams, destparams, debug, src, tb, useasync):
        threading.Thread.__init__(self)
        self.srcparams = srcparams
        self.destparams = destparams
        self.src = src
        self.debug = debug
        self.tb = tb
        self.useasync = useasync
    def run(self):
        if self.useasync:
            loop = asyncio.get_event_loop()
            if loop is None:
                loop = asyncio.new_event_loop()
                asyncio.set_event_loop(loop)
        conn1 = getMySQLConnUsingParams(self.srcparams)
        csr1 = conn1.cursor()
        conn2 = getMySQLConnUsingParams(self.destparams)
        csr2 = conn2.cursor()
        doCompareTable(csr1, csr2, self.src, self.tb, self.useasync, self.debug)
        closeCursor(csr1)
        closeCursor(csr2)
        closeConnection(conn1)
        closeConnection(conn2)

def getMySQLConnUsingParams(params):
    conn = getMySQLConn(params['host'], params['port'], params['user'],
            params['password'], params['db'])
    return conn

def getOrderBy(csr, tbname, cols, src, debug):
    if src == 'mysql' or src == 'proxysql':
        pris = getMySQLPrimaryKeysCursor(csr, tbname)
        if pris is not None and len(pris) > 0:
            if debug:
                print("(table:%s) found primary key(s): %s" % (tbname, str(pris)))
            return ",".join(pris)
        uniqs = getMySQLUniqueKeysCursor(csr, tbname)
        if uniqs is not None and len(uniqs) > 0:
            if debug:
                print("(table:%s) found unique key(s): %s" % (tbname, str(uniqs)))
            return ",".join(uniqs)
        return ",".join(cols)
    else:
        return ",".join(cols)

def doCompareTable(csr1, csr2, src, tb, useasync, debug):
    cols = getColNamesCursor(csr1,  tb)
    orderby = getOrderBy(csr1, tb, cols, src, debug)
    if cols is None:
        print('can not get column list')
        return False
    colist=",".join(cols)
    if useasync:
        ret = compareTableCursorAsync(csr1, csr2, tb, colist, debug, orderby)
    else:
        ret = compareTableCursorMT(csr1, csr2, tb, colist, debug, orderby)
    #ret = compareTableCursorUsingDiff(csr1, csr2, tb, colist, debug, orderby)
    if ret:
        if debug:
            print('finish checking table %s' % tb)
        return True
    else:
        print('fail to check table %s' % tb)
        return False

if __name__ == '__main__':
    parser = argparse.ArgumentParser(description='Specify the arguments.')
    parser.add_argument('--cdc', type=str, help="cdc addresses", default="192.168.0.136:18002")
    parser.add_argument('--metadbs', type=str, help="meta addresses", default="192.168.0.16:3306")
    parser.add_argument('--job_name', type=str, help="job name", default="mysql")
    parser.add_argument('--dump_tables', type=str, help="tables to dump", default="cdcdb.*")
    #parser.add_argument('--cdc', type=str, help="cdc addresses", required=True)
    #parser.add_argument('--metadbs', type=str, help="meta addresses", required=True)
    #parser.add_argument('--job_name', type=str, help="job name", required=True)
    #parser.add_argument('--dump_tables', type=str, help="tables to dump", required=True)
    parser.add_argument('--src_host', type=str, help="source host/ip", default="192.168.0.16")
    parser.add_argument('--src_port', type=int, help="source port", default=3306)
    parser.add_argument('--src_user', type=str, help="source user", default="cdcuser")
    parser.add_argument('--src_pass', type=str, help="source password", default="cdcpasswd")
    parser.add_argument('--src_db', type=str, help="source database name", default="cdcdb")
    parser.add_argument('--dest_host', type=str, help="destination host/ip", default="192.168.0.110")
    parser.add_argument('--dest_port', type=int, help="destination port(MySQL protocol)", default=47002)
    parser.add_argument('--dest_user', type=str, help="destination user", default="abc")
    parser.add_argument('--dest_pass', type=str, help="destination password", default="abc")
    parser.add_argument('--dest_db', type=str, help="klustron database name", default="cdcdb")
    parser.add_argument('--src', type=str, help="source", required=True, choices=["mysql", "proxysql", "klustron"])
    parser.add_argument('--dest', type=str, help="destination", required=True, choices=["mysql", "proxysql", "klustron"])
    parser.add_argument('--skipcdc', help="whether to skip cdc", default=False, action='store_true')
    parser.add_argument('--debug', help="whether to turn on all debug", default=False, action='store_true')
    parser.add_argument('--cdcdebug', help="whether to turn on cdc operation debug", default=False, action='store_true')
    parser.add_argument('--checkdebug', help="whether to turn on check operation debug", default=False, action='store_true')
    parser.add_argument('--useasync', help="whether to use asyncio", default=False, action='store_true')
    parser.add_argument('--thread', help="max threads used for comparison", type=int, default=4)
    args = parser.parse_args()
    job_params = {
            "cdc": args.cdc,
            "metadbs": args.metadbs,
            "job_name": args.job_name,
            "dump_tables": args.dump_tables
            }
    src_params = {
            "host": args.src_host,
            "port": args.src_port,
            "user": args.src_user,
            "password": args.src_pass,
            "db": args.src_db
            }
    dest_params = {
            "host": args.dest_host,
            "port": args.dest_port,
            "user": args.dest_user,
            "password": args.dest_pass,
            "db": args.dest_db
            }
    check_params = {
            "alldebug": args.debug,
            "cdcdebug": args.cdcdebug,
            "checkdebug": args.checkdebug,
            "src": args.src,
            "dest": args.dest,
            "useasync": args.useasync,
            "thread": args.thread
            }
    if args.skipcdc:
        checkProcessNoCDC(job_params, src_params, dest_params, check_params)
    else:
        checkProcess(job_params, src_params, dest_params, check_params)

