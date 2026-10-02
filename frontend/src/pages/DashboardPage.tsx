import {
  CheckCircleOutlined,
  ClockCircleOutlined,
  CloseCircleOutlined,
  FileTextOutlined,
  RiseOutlined,
  SafetyCertificateOutlined,
  TeamOutlined,
  ThunderboltOutlined,
} from '@ant-design/icons'
import { Table, Tag, Typography } from 'antd'
import type { ColumnsType } from 'antd/es/table'
import dayjs from 'dayjs'
import 'dayjs/locale/id'
import type { ReactNode } from 'react'
import { useAuth } from '../auth/AuthContext'
import styles from './DashboardPage.module.css'

dayjs.locale('id')

type Kpi = {
  key: string
  label: string
  value: string
  delta: string
  up: boolean
  icon: ReactNode
  tone: 'blue' | 'green' | 'amber' | 'violet' | 'cyan' | 'rose'
}

type JtoRow = {
  key: string
  kontrak: string
  debitur: string
  angsuran: string
  status: string
}

const KPIS: Kpi[] = [
  {
    key: 'pengajuan',
    label: 'Total Pengajuan',
    value: '1.248',
    delta: '+12,4%',
    up: true,
    icon: <FileTextOutlined />,
    tone: 'blue',
  },
  {
    key: 'disetujui',
    label: 'Disetujui',
    value: '862',
    delta: '+8,1%',
    up: true,
    icon: <CheckCircleOutlined />,
    tone: 'green',
  },
  {
    key: 'ditolak',
    label: 'Ditolak',
    value: '94',
    delta: '-3,2%',
    up: false,
    icon: <CloseCircleOutlined />,
    tone: 'rose',
  },
  {
    key: 'proses',
    label: 'Dalam Proses',
    value: '292',
    delta: '+5,6%',
    up: true,
    icon: <ClockCircleOutlined />,
    tone: 'amber',
  },
  {
    key: 'debitur',
    label: 'Total Debitur',
    value: '4.531',
    delta: '+2,9%',
    up: true,
    icon: <TeamOutlined />,
    tone: 'violet',
  },
  {
    key: 'outstanding',
    label: 'Outstanding',
    value: 'Rp 18,4 M',
    delta: '+4,7%',
    up: true,
    icon: <RiseOutlined />,
    tone: 'cyan',
  },
]

const JTO_ROWS: JtoRow[] = [
  { key: '1', kontrak: 'KTR-2025-08421', debitur: 'Budi Santoso', angsuran: 'Rp 1.250.000', status: 'Jatuh Tempo' },
  { key: '2', kontrak: 'KTR-2025-08390', debitur: 'Siti Aminah', angsuran: 'Rp 980.000', status: 'Jatuh Tempo' },
  { key: '3', kontrak: 'KTR-2025-08355', debitur: 'Andi Wijaya', angsuran: 'Rp 1.450.000', status: 'Lewat 1 Hari' },
  { key: '4', kontrak: 'KTR-2025-08210', debitur: 'Rina Marlina', angsuran: 'Rp 875.000', status: 'Jatuh Tempo' },
  { key: '5', kontrak: 'KTR-2025-08188', debitur: 'Hendra Kusuma', angsuran: 'Rp 1.100.000', status: 'Lewat 2 Hari' },
]

const jtoColumns: ColumnsType<JtoRow> = [
  { title: 'No. Kontrak', dataIndex: 'kontrak', key: 'kontrak' },
  { title: 'Debitur', dataIndex: 'debitur', key: 'debitur' },
  { title: 'Angsuran', dataIndex: 'angsuran', key: 'angsuran' },
  {
    title: 'Status',
    dataIndex: 'status',
    key: 'status',
    render: (value: string) => <Tag color="error">{value}</Tag>,
  },
]

function LineChartStub() {
  return (
    <svg className={styles.chartSvg} viewBox="0 0 420 180" role="img" aria-label="Tren pengajuan kredit">
      <defs>
        <linearGradient id="trenFill" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0%" stopColor="#1967D2" stopOpacity="0.28" />
          <stop offset="100%" stopColor="#1967D2" stopOpacity="0" />
        </linearGradient>
      </defs>
      {[40, 80, 120, 160].map((y) => (
        <line key={y} x1="32" x2="400" y1={y} y2={y} stroke="#E5E7EB" strokeWidth="1" />
      ))}
      <path
        d="M32 140 C70 130, 100 90, 140 100 S210 40, 250 70 S320 120, 360 55 S390 40, 400 48"
        fill="none"
        stroke="#1967D2"
        strokeWidth="3"
        strokeLinecap="round"
      />
      <path
        d="M32 140 C70 130, 100 90, 140 100 S210 40, 250 70 S320 120, 360 55 S390 40, 400 48 V180 H32 Z"
        fill="url(#trenFill)"
      />
      {['Jan', 'Feb', 'Mar', 'Apr', 'Mei', 'Jun'].map((m, i) => (
        <text key={m} x={32 + i * 72} y={172} fill="#9CA3AF" fontSize="11">
          {m}
        </text>
      ))}
    </svg>
  )
}

function DonutStub() {
  return (
    <div className={styles.donutWrap}>
      <svg className={styles.donutSvg} viewBox="0 0 140 140" aria-hidden>
        <circle cx="70" cy="70" r="48" fill="none" stroke="#E5E7EB" strokeWidth="16" />
        <circle
          cx="70"
          cy="70"
          r="48"
          fill="none"
          stroke="#1967D2"
          strokeWidth="16"
          strokeDasharray="180 302"
          strokeLinecap="round"
          transform="rotate(-90 70 70)"
        />
        <circle
          cx="70"
          cy="70"
          r="48"
          fill="none"
          stroke="#22C55E"
          strokeWidth="16"
          strokeDasharray="90 302"
          strokeDashoffset="-180"
          transform="rotate(-90 70 70)"
        />
        <circle
          cx="70"
          cy="70"
          r="48"
          fill="none"
          stroke="#F59E0B"
          strokeWidth="16"
          strokeDasharray="32 302"
          strokeDashoffset="-270"
          transform="rotate(-90 70 70)"
        />
        <text x="70" y="66" textAnchor="middle" fill="#1F2937" fontSize="18" fontWeight="700">
          1.248
        </text>
        <text x="70" y="84" textAnchor="middle" fill="#6B7280" fontSize="10">
          Total
        </text>
      </svg>
      <ul className={styles.legend}>
        <li>
          <span className={styles.dot} style={{ background: '#1967D2' }} /> Disetujui 69%
        </li>
        <li>
          <span className={styles.dot} style={{ background: '#22C55E' }} /> Proses 23%
        </li>
        <li>
          <span className={styles.dot} style={{ background: '#F59E0B' }} /> Ditolak 8%
        </li>
      </ul>
    </div>
  )
}

function HBarStub() {
  const rows = [
    { name: 'Jakarta', pct: 88 },
    { name: 'Bandung', pct: 72 },
    { name: 'Surabaya', pct: 64 },
    { name: 'Medan', pct: 48 },
    { name: 'Makassar', pct: 36 },
  ]
  return (
    <div className={styles.hbarList}>
      {rows.map((r) => (
        <div key={r.name} className={styles.hbarRow}>
          <span className={styles.hbarLabel}>{r.name}</span>
          <div className={styles.hbarTrack}>
            <div className={styles.hbarFill} style={{ width: `${r.pct}%` }} />
          </div>
          <span className={styles.hbarPct}>{r.pct}%</span>
        </div>
      ))}
    </div>
  )
}

function VBarStub() {
  const bars = [42, 58, 50, 74, 66, 88, 70]
  const labels = ['Sen', 'Sel', 'Rab', 'Kam', 'Jum', 'Sab', 'Min']
  return (
    <div className={styles.vbar}>
      <div className={styles.vbarChart}>
        {bars.map((h, i) => (
          <div key={labels[i]} className={styles.vbarCol}>
            <div className={styles.vbarBar} style={{ height: `${h}%` }} />
            <span>{labels[i]}</span>
          </div>
        ))}
      </div>
    </div>
  )
}

export function DashboardPage() {
  const { user } = useAuth()
  const name = user?.fullName?.trim() || user?.username || 'Pengguna'
  const nowLabel = dayjs().format('dddd, D MMMM YYYY | HH:mm [WIB]')

  return (
    <div className={styles.page}>
      <section className={styles.hero}>
        <div className={styles.heroBg} />
        <div className={styles.heroOverlay} />
        <div className={styles.heroContent}>
          <div className={styles.heroCopy}>
            <Typography.Title level={3} className={styles.heroTitle}>
              Selamat Datang, {name}!
            </Typography.Title>
            <p className={styles.heroDate}>{nowLabel}</p>
            {user?.lastLoginAt ? (
              <p className={styles.heroSub}>
                Login terakhir: {dayjs(user.lastLoginAt).format('dddd, D MMMM YYYY HH:mm')}
              </p>
            ) : null}
            <p className={styles.heroSub}>
              Pantau pengajuan, pencairan, dan kolektabilitas dalam satu tampilan.
            </p>
          </div>
          <div className={styles.heroPills}>
            <div className={styles.heroPill}>
              <ThunderboltOutlined />
              <span>Proses Cepat</span>
            </div>
            <div className={styles.heroPill}>
              <TeamOutlined />
              <span>Layanan Profesional</span>
            </div>
            <div className={styles.heroPill}>
              <SafetyCertificateOutlined />
              <span>Solusi Terpercaya</span>
            </div>
          </div>
        </div>
      </section>

      <section className={styles.kpiGrid}>
        {KPIS.map((kpi) => (
          <article key={kpi.key} className={`${styles.kpiCard} ${styles[`tone_${kpi.tone}`]}`}>
            <div className={styles.kpiIcon}>{kpi.icon}</div>
            <div className={styles.kpiBody}>
              <span className={styles.kpiLabel}>{kpi.label}</span>
              <strong className={styles.kpiValue}>{kpi.value}</strong>
              <span className={kpi.up ? styles.deltaUp : styles.deltaDown}>
                {kpi.delta} vs bulan lalu
              </span>
            </div>
          </article>
        ))}
      </section>

      <section className={styles.chartsRow}>
        <article className={styles.panel}>
          <header className={styles.panelHead}>
            <h3>Tren Pengajuan Kredit</h3>
            <span>6 bulan terakhir · data contoh</span>
          </header>
          <LineChartStub />
        </article>
        <article className={styles.panel}>
          <header className={styles.panelHead}>
            <h3>Status Pengajuan</h3>
            <span>Distribusi · data contoh</span>
          </header>
          <DonutStub />
        </article>
      </section>

      <section className={styles.chartsRow}>
        <article className={styles.panel}>
          <header className={styles.panelHead}>
            <h3>Outstanding per Cabang</h3>
            <span>Top 5 · data contoh</span>
          </header>
          <HBarStub />
        </article>
        <article className={styles.panel}>
          <header className={styles.panelHead}>
            <h3>Realisasi Pencairan</h3>
            <span>Minggu ini · data contoh</span>
          </header>
          <VBarStub />
        </article>
      </section>

      <section className={styles.panel}>
        <header className={styles.panelHead}>
          <h3>Jatuh Tempo (JTO) Hari Ini</h3>
          <span>Data contoh — belum terhubung API</span>
        </header>
        <Table
          size="middle"
          pagination={false}
          columns={jtoColumns}
          dataSource={JTO_ROWS}
          rowKey="key"
        />
      </section>
    </div>
  )
}
