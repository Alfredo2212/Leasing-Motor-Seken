import { FileImageOutlined } from '@ant-design/icons'
import { MasterGroupLayout } from '../master/MasterGroupLayout'

export function BapLayout() {
  return (
    <MasterGroupLayout
      title="BAP"
      description="Laporan teks BAP dan paket Foto Agunan"
      icon={<FileImageOutlined />}
      crumbs={[
        { label: 'Dashboard', to: '/' },
        { label: 'Pengajuan Kredit', to: '/pengajuan' },
        { label: 'BAP' },
      ]}
      tabs={[
        { key: 'laporan', path: '/pengajuan/bap', label: 'Laporan BAP' },
        { key: 'foto', path: '/pengajuan/bap/foto', label: 'Foto Agunan' },
      ]}
    />
  )
}
