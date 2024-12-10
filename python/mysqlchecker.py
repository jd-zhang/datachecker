#! /usr/bin/env python

import sys
import argparse
import re

from util import *

# check the state of the cdc job first:
# if the error_code is not 0 and error_info is not Ok, keep retrying.
# if both dump_state and dispatch_state is running, start from stop_dump_job
# if dump_state is 'stop by manual', and dispatch state is running, start from getting GTIDs and cdcStopGtidsPos
# if dump_state is running and dispatch state is 'stop by manual', first startDispatchWrite, then sleep, and then start from stop_dump_job.
# the case of dump_state=='stop by manual' and dispatch_sate=='stop by manual' does not exist?

def checkProcess(job_params, srcparams, destparams, src, dest, debug=False):
    if debug:
        print("check with cdc")
        print("from %s to %s" % (src, dest))
        print("job_params:\n%s" % str(job_params))
        print("src: %s, params:\n%s" % (src, str(srcparams)))
        print("dest: %s, params:\n%s" % (dest, str(destparams)))
    dump_stop_str = 'stop by manual'
    dispatch_stop_str = 'stop by manual'
    worker = getCDCPrimary(job_params['cdc'], debug)
    if worker is None:
        print("No primary for cdc nodes, quit")
        return False
    r = cdcGetJobState(worker, job_params['metadbs'],
            job_params['job_name'], job_params['dump_tables'], debug)
    if r is None or r['error_code'] != '0':
        print('cdcGetJobState error!')
        return False
    dump_st0 = r['stateobj']['dump_state']
    dispatch_st0 = r['stateobj']['dispatch_state']
    # make it run if dispatch write is stopped.
    if dispatch_st0 == dispatch_stop_str:
        ret = cdcStartDispatchWrite(worker, job_params['metadbs'],
            job_params['job_name'], job_params['dump_tables'],  debug)
        if debug:
            print("start dispatch write at %s : %s" % (str(time.ctime()), str(ret)))
        time.sleep(20)
    # stop dump if it is running
    if dump_st0 != dump_stop_str:
        print("stop dump job")
        ret = cdcStopDumpJob(worker, job_params['metadbs'],
            job_params['job_name'], job_params['dump_tables'], debug)
        if debug:
            print("stop dump job at %s : %s" % (str(time.ctime()), str(ret)))
    # always stop 20 for seconds, during debug mode.
    if debug:
        time.sleep(20)
    else:
        time.sleep(5)
    print("wait for dump job to stop ...")
    waitForStopDump(worker, job_params['metadbs'],
            job_params['job_name'], job_params['dump_tables'], debug)
    if debug:
        sec=50
        print("sleep %d seconds: " % sec)
        i=0
        while i < sec:
            time.sleep(1)
            i+=1
            print(i, end=' ', flush=True)
        print("")
    else:
        time.sleep(10)
    params = srcparams
    conn1 = getMySQLConn(params['host'], params['port'], params['user'],
            params['password'], params['db'])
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
            gtidpos = "1@%s" % gtid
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
            job_params['job_name'], job_params['dump_tables'],  gtidpos, debug)
    if debug:
        print("set stop gtids pos at %s : %s" % (str(time.ctime()), str(ret)))
    print("wait for dispatch write job to stop ...")
    waitForGTIDPos(worker, job_params['metadbs'],
            job_params['job_name'], job_params['dump_tables'], debug)
    params = destparams
    conn2 = getMySQLConn(params['host'], params['port'], params['user'],
            params['password'], params['db'])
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
    print("start dispatch write job")
    ret = cdcStartDispatchWrite(worker, job_params['metadbs'],
            job_params['job_name'], job_params['dump_tables'],  debug)
    if debug:
        print("start dispatch write at %s : %s" % (str(time.ctime()), str(ret)))
    doCompare(csr1, csr2, src, job_params['dump_tables'], srcparams['db'], debug)
    csr2.close()
    csr1.close()
    conn2.close()
    conn1.close()

def checkProcessNoCDC(job_params, srcparams, destparams, src, dest, debug=False):
    if debug:
        print("check without cdc")
        print("from %s to %s" % (src, dest))
        print("job_params:\n%s" % str(job_params))
        print("src: %s, params:\n%s" % (src, str(srcparams)))
        print("dest: %s, params:\n%s" % (dest, str(destparams)))
    params = srcparams
    conn1 = getMySQLConn(params['host'], params['port'], params['user'],
            params['password'], params['db'])
    if conn1 is None:
        print('can not connect to source database')
        return False
    csr1 = conn1.cursor()
    params = destparams
    conn2 = getMySQLConn(params['host'], params['port'], params['user'],
            params['password'], params['db'])
    if conn2 is None:
        print('can not connect to dest database')
        return False
    csr2 = conn2.cursor()
    doCompare(csr1, csr2, src, job_params['dump_tables'], srcparams['db'], debug)
    csr2.close()
    csr1.close()
    conn2.close()
    conn1.close()

def getOrderBy(csr, tbname, cols, src, debug):
    if src == 'mysql' or src == 'proxysql':
        pris = getMySQLPrimaryKeysCursor(csr, tbname)
        if pris is not None and len(pris) > 0:
            if debug:
                print("found primary key(s): %s" % str(pris))
            return ",".join(pris)
        uniqs = getMySQLUniqueKeysCursor(csr, tbname)
        if uniqs is not None and len(uniqs) > 0:
            if debug:
                print("found unique key(s): %s" % str(uniqs))
            return ",".join(uniqs)
        return ",".join(cols)
    else:
        return ",".join(cols)

def doCompare(csr1, csr2, src, dump_tables, srcdb, debug=False):
    tbs=getTableNamesCursor(csr1)
    if debug:
        print("found tables:%s" % str(tbs))
    if tbs is None:
        print('can not get table list')
        return False
    for tb in tbs:
        if tb == 'kunlun_cdc_dump_state':
            continue
        reobj = re.match(dump_tables, '%s.%s' % (srcdb, tb))
        if reobj is not None:
            print('checking table %s' % tb)
            cols = getColNamesCursor(csr1,  tb)
            orderby = getOrderBy(csr1, tb, cols, src, debug)
            if cols is None:
                print('can not get column list')
                return False
            colist=",".join(cols)
            ret = compareTableCursor(csr1, csr2, tb, colist, debug, orderby)
            #ret = compareTableCursorUsingDiff(csr1, csr2, tb, colist, debug, orderby)
            if ret:
                print('finish checking table %s' % tb)
            else:
                print('fail to check table %s' % tb)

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
    parser.add_argument('--debug', help="whether to turn on debug", default=False, action='store_true')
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
    if args.skipcdc:
        checkProcessNoCDC(job_params, src_params, dest_params, args.src, args.dest, args.debug)
    else:
        checkProcess(job_params, src_params, dest_params, args.src, args.dest, args.debug)

