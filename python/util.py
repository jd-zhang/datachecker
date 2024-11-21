#/usr/bin/env python

import requests
import time
import json
import mysql.connector
import mysql.connector.constants
import os
import time

def getTime():
    return int(time.time())

def get_mysql_conn_params(host, port, user, password, dbname):
    mysql_conn_params = {}
    mysql_conn_params['host'] = host
    mysql_conn_params['port'] = port
    mysql_conn_params['user'] = user
    mysql_conn_params['password'] = password
    mysql_conn_params['database'] = dbname
    mysql_conn_params['use_pure'] = True
    if 'ssl_disabled' in mysql.connector.constants.DEFAULT_CONFIGURATION:
        mysql_conn_params['ssl_disabled'] = True
    return mysql_conn_params

def getString(val):
    if type(val) is not str:
        return val.decode()
    else:
        return val

def getMySQLConn(host, port, user, password, dbname):
    mysql_conn_params = get_mysql_conn_params(host, port, user, password, dbname)
    conn = None
    try:
        conn = mysql.connector.connect(**mysql_conn_params)
    except mysql.connector.errors.InterfaceError as err:
        pass
    return conn

# here do not close cursor
def getColNamesCursor(csr1, table_name):
    try:
        csr1.execute("select * from %s limit 1" % table_name) 
        csr1.fetchall()
        cols = csr1.column_names
        return cols
    except mysql.connector.errors.InterfaceError as err:
        return []

def getColNames(conn1, table_name):
    csr1 = conn1.cursor()
    ret = getColNamesCursor(csr1, table_name)
    csr1.close()
    return ret

# do not close cursor here.
def getTableNamesCursor(csr1):
    try:
        csr1.execute("show tables")
        rows = csr1.fetchall()
        names=[]
        for row in rows:
            val = getString(row[0])
            names.append(val)
        return names
    except mysql.connector.errors.InterfaceError as err:
        return []

def getTableNames(conn1):
    csr1 = conn1.cursor()
    ret = getTableNamesCursor(csr1)
    csr1.close()
    return ret

# Here we just use cursor, but not close it.
def dumpTableToFileCursor(csr, table_name, colist, outfile):
    outf = open(outfile, 'w')
    try:
        csr.execute("select %s from %s order by %s" % (colist, table_name, colist))
        rows = csr.fetchall()
        for row in rows:
            print('[%s]->%s' % (colist, row), file=outf)
    except mysql.connector.errors.InterfaceError as err:
        pass
    outf.close()

def dumpTableToFile(conn, table_name, colist, outfile):
    csr = conn.cursor()
    dumpTableToFileCursor(csr, table_name, colist, outfile)
    csr.close()

# here we just use cursors, but not close them.
def compareTableCursor(csr1, csr2, table_name, colist):
    try:
        fname1 = "__records1"
        fname2 = "__records2"
        dumpTableToFileCursor(csr1, table_name, colist, fname1)
        dumpTableToFileCursor(csr2, table_name, colist, fname2)
        ret = os.system("diff %s %s" % (fname1, fname2))
        if ret == 0:
            print("records are same!")
    except mysql.connector.errors.InterfaceError as err:
        pass

def compareTable(conn1, conn2, table_name):
    cols = getColNames(conn1, table_name)
    colist = ",".join(cols)
    csr1 = conn1.cursor()
    csr2 = conn1.cursor()
    compareTableCursor(csr1, csr2, table_name, colist)
    csr1.close()
    csr2.close()

def getCDCEndPoint(ipport):
    return "http://"+ipport+"/kunlun_cdc"

def postRequests(url, reqdata, maxtry=10):
    i = 0
    while i < maxtry:
        try:
            r = requests.post(url, data=reqdata)
            return r
        except requests.exceptions.RequestException as ex:
            time.sleep(10)
        i += 1
    raise RuntimeError("fail to send request to %s" % url)

def getCDCPrimary(urls, debug=False):
    urllist=urls.split(",")
    reqobj = {
        "version": "1.0",
        "job_id": "",
        "job_type": "get_leader",
        "timestamp": str(getTime()),
        "user_name": "test"
        }
    reqstr = json.dumps(reqobj)
    for u in urllist:
        u = getCDCEndPoint(u)
        r = postRequests(u, reqstr)
        if not r.ok:
            continue
        repobj = r.json()
        if debug:
            print("get_leader response:"+str(repobj))
        if repobj['error_code'] == '0':
            return repobj['attachment']['ipPort']
    return None

# THe cursor should be just created
# it returns a gtid, and start transaction with consistent snapshot in cursor
def getMySQLGTID(cur):
    try:
        cur.execute('flush table with read lock')
        #cur.fetchall()
        cur.execute('select @@gtid_executed')
        row = cur.fetchall()[0]
        gtid = getString(row[0])
        cur.execute('unlock tables')
        cur.execute('start transaction with consistent snapshot')
        return gtid
    except mysql.connector.errors.InterfaceError as err:
        print(str(err))
        raise
    return None

def getKlustronGTIDs(cur):
    try:
        cur.execute('start transaction with snapshot')
        #cur.fetchall()
        cur.execute("show status like 'Binlog_snapshot_gtid_executed' ")
        rows = cur.fetchall()
        gtids = []
        for row in rows:
            gtids.append([str(row[2]), getString(row[1])])
        return gtids
    except mysql.connector.errors.InterfaceError as err:
        print(str(err))
        raise
    return None

def cdcStopDumpJob(ipport, metadb, cluster_name, dump_tables, debug=False):
    reqobj = {
        "version": "1.0",
        "job_id": "",
        "job_type": "stop_dump_job",
        "timestamp": str(getTime()),
        "user_name": "test",
        "paras": {
            "meta_db": metadb,
            "cluster_name": cluster_name,
            "dump_tables": dump_tables
            }
        }
    reqstr = json.dumps(reqobj)
    endp = getCDCEndPoint(ipport)
    r = postRequests(endp, reqstr)
    if not r.ok:
        if debug:
            print("bad return code for stop_dump_job")
        return False
    repobj = r.json()
    if debug:
        print("stop_dump_job response:"+str(repobj))
    errcode = repobj['error_code']
    status = repobj['status']
    if errcode == '0' and status == 'Done':
        return True
    else:
        return False

def cdcStopGtidsPos(ipport, metadb, cluster_name, dump_tables, gtidspos, debug=False):
    reqobj = {
        "version": "1.0",
        "job_id": "",
        "job_type": "stop_gtids_pos",
        "timestamp": str(getTime()),
        "user_name": "test",
        "paras": {
            "meta_db": metadb,
            "cluster_name": cluster_name,
            "dump_tables": dump_tables,
            "gtids_pos": gtidspos
            }
        }
    reqstr = json.dumps(reqobj)
    endp = getCDCEndPoint(ipport)
    r = postRequests(endp, reqstr)
    if not r.ok:
        if debug:
            print("bad return code for stop_gtids_pos")
        return False
    repobj = r.json()
    if debug:
        print("stop_gtids_pos response:"+str(repobj))
    errcode = repobj['error_code']
    status = repobj['status']
    if errcode == '0' and status == 'Done':
        return True
    else:
        return False

def cdcGetJobState(ipport, metadb, cluster_name, dump_tables):
    reqobj = {
        "version": "1.0",
        "job_id": "",
        "job_type": "get_job_state",
        "timestamp": str(getTime()),
        "user_name": "test",
        "paras": {
            "meta_db": metadb,
            "cluster_name": cluster_name,
            "dump_tables": dump_tables
            }
        }
    reqstr = json.dumps(reqobj)
    endp = getCDCEndPoint(ipport)
    r = postRequests(endp, reqstr)
    return r

def waitForStopDump(ipport, metadb, cluster_name, dump_tables, debug=False):
    while True:
        r = cdcGetJobState(ipport, metadb, cluster_name, dump_tables)
        if r is None or not r.ok:
            if debug:
                print("bad return for get_job_state")
            time.sleep(5)
            continue
        repobj = r.json()
        if debug:
            print("get_job_state response:"+str(repobj))
        errcode = repobj['error_code']
        if not errcode == '0':
            time.sleep(5)
            continue
        stateobj = json.loads(repobj['attachment'][0]['sync_state'])
        dumpstate = stateobj['dump_state']
        if dumpstate == 'stop by manual':
            break
        time.sleep(5)
        continue

def waitForGTIDPos(ipport, metadb, cluster_name, dump_tables, debug=False):
    while True:
        r = cdcGetJobState(ipport, metadb, cluster_name, dump_tables)
        if not r.ok:
            if debug:
                print("bad return code for get_job_state")
            time.sleep(5)
            continue
        repobj = r.json()
        if debug:
            print("get_job_state response:"+str(repobj))
        errcode = repobj['error_code']
        if not errcode == '0':
            time.sleep(5)
            continue
        stateobj = json.loads(repobj['attachment'][0]['sync_state'])
        state = stateobj['dispatch_state']
        if state == 'stop by manual':
            break
        time.sleep(5)
        continue

def cdcStartDispatchWrite(ipport, metadb, cluster_name, dump_tables, debug=False):
    reqobj = {
        "version": "1.0",
        "job_id": "",
        "job_type": "start_dispatch_write",
        "timestamp": str(getTime()),
        "user_name": "test",
        "paras": {
            "meta_db": metadb,
            "cluster_name": cluster_name,
            "dump_tables": dump_tables
            }
        }
    reqstr = json.dumps(reqobj)
    endp = getCDCEndPoint(ipport)
    r = postRequests(endp, reqstr)
    if not r.ok:
        if debug:
            print("bad return code for start_dispatch_write")
        return False
    repobj = r.json()
    if debug:
        print("start_dispatch_write response:"+str(repobj))
    errcode = repobj['error_code']
    status = repobj['status']
    if errcode == '0' and status == 'Done':
        return True
    else:
        return False
