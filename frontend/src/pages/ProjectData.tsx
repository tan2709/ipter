import React, { useState, useEffect, useCallback, useMemo } from 'react';
import { useSearchParams } from 'react-router-dom';
import { Card, CardContent, CardDescription, CardHeader, CardTitle } from '../components/ui/card';
import { Button } from '../components/ui/button';
import { Input } from '../components/ui/input';
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '../components/ui/select';
import { Badge } from '../components/ui/badge';
import { Tabs, TabsContent, TabsList, TabsTrigger } from '../components/ui/tabs';
import { Dialog, DialogContent, DialogHeader, DialogTitle, DialogTrigger } from '../components/ui/dialog';
import { useToast } from '../components/ui/toast';
import {
  Database,
  Eye,
  Package,
  Truck,
  FileText,
  Clock,
  CheckCircle,
  AlertCircle,
  BarChart3,
  RefreshCw,
  Search,
  Image as ImageIcon,
  Hash,
  AlertTriangle,
  Copy,
  XCircle,
  X,
  Plus,
  Edit,
  Trash2,
  Save,
  Settings,
  ChevronLeft,
  ChevronRight
} from 'lucide-react';
import { projectAPI, ProjectResponse, ProjectStatus, MasterDataResponse, VerificationStatusResponse, ProjectViewDataResponse, CreateMasterDataRequest, UpdateMasterDataRequest, MasterDataListResponse } from '../services/api';
import { AuditLogger } from '../utils/auditLogger';
import { useAuth } from '../contexts/AuthContext';

const ProjectData: React.FC = () => {
  const { user } = useAuth();
  const { showToast } = useToast();
  const [searchParams] = useSearchParams();
  const [activeProjects, setActiveProjects] = useState<ProjectResponse[]>([]);
  const [selectedProject, setSelectedProject] = useState<ProjectResponse | null>(null);
  const [isLoading, setIsLoading] = useState(false);
  const [isLoadingProjects, setIsLoadingProjects] = useState(true);
  const [verificationData, setVerificationData] = useState<VerificationStatusResponse | null>(null);
  const [isLoadingVerification, setIsLoadingVerification] = useState(false);
  const [projectViewData, setProjectViewData] = useState<ProjectViewDataResponse | null>(null);
  const [isLoadingProjectView, setIsLoadingProjectView] = useState(false);
  const [activeTab, setActiveTab] = useState('details');
  const [selectedStatistic, setSelectedStatistic] = useState<string | null>(null);
  const [verificationFilter, setVerificationFilter] = useState<'all' | 'matched' | 'unmatched' | 'duplicates'>('all');
  const [searchSerial, setSearchSerial] = useState('');
  const [imageBlobUrls, setImageBlobUrls] = useState<Map<string, string>>(new Map());

  // Filter and search states for verification matrix
  const [matrixSearchTerm, setMatrixSearchTerm] = useState('');
  const [matrixStatusFilter, setMatrixStatusFilter] = useState<'all' | 'verified' | 'unverified'>('all');

  // Horizontal scrolling state for verification matrix
  const [matrixScrollPosition, setMatrixScrollPosition] = useState(0);
  const [showLeftArrow, setShowLeftArrow] = useState(false);
  const [showRightArrow, setShowRightArrow] = useState(false);

  // Master list management states
  const [masterDataList, setMasterDataList] = useState<MasterDataResponse[]>([]);
  const [isAddingSerial, setIsAddingSerial] = useState(false);
  const [newSerial, setNewSerial] = useState('');
  const [editingSerial, setEditingSerial] = useState<string | null>(null);
  const [editSerialValue, setEditSerialValue] = useState('');
  const [deleteConfirmSerial, setDeleteConfirmSerial] = useState<string | null>(null);
  const [isLoadingMasterData, setIsLoadingMasterData] = useState(false);

  // Function to fetch image with authentication and create blob URL
  const fetchImageBlob = useCallback(async (imageId: string): Promise<string | null> => {
    try {
      // Check if we already have a blob URL for this image
      if (imageBlobUrls.has(imageId)) {
        return imageBlobUrls.get(imageId)!;
      }

      const blob = await projectAPI.fetchImageBlob(imageId);
      const blobUrl = URL.createObjectURL(blob);

      // Store the blob URL for future use
      setImageBlobUrls(prev => new Map(prev).set(imageId, blobUrl));

      return blobUrl;
    } catch (error) {
      console.error('Error fetching image:', error);
      return null;
    }
  }, [imageBlobUrls]);

  // Cleanup blob URLs when component unmounts
  useEffect(() => {
    return () => {
      imageBlobUrls.forEach(url => URL.revokeObjectURL(url));
    };
  }, [imageBlobUrls]);



  // Load master data when project is selected
  const loadMasterData = useCallback(async (projectId: string) => {
    try {
      setIsLoadingMasterData(true);
      const response = await projectAPI.getMasterData(projectId, 0, 1000); // Load all master data
      setMasterDataList(response.data);
    } catch (error: any) {
      console.error('Error loading master data:', error);
      showToast('Failed to load master data', 'error');
    } finally {
      setIsLoadingMasterData(false);
    }
  }, [showToast]);

  // Master list management functions with CRUD operations
  const handleAddSerial = async () => {
    if (!selectedProject || !newSerial.trim()) return;

    // Check if serial already exists
    const existingSerial = masterDataList.find(item => item.container_number === newSerial.trim());
    if (existingSerial) {
      showToast('Serial already exists in master list', 'error');
      return;
    }

    try {
      const request: CreateMasterDataRequest = {
        project_id: selectedProject.id,
        container_number: newSerial.trim(),
        is_validated: true
      };

      const newMasterData = await projectAPI.createMasterData(request);
      setMasterDataList(prev => [...prev, newMasterData]);
      setNewSerial('');
      setIsAddingSerial(false);
      showToast(`Serial "${newSerial.trim()}" added to master list`, 'success');

      // Log the action
      if (user?.username) {
        AuditLogger.logButtonClick(user.username, 'Add Master Serial', 'Project Data');
      }
    } catch (error: any) {
      console.error('Error adding serial:', error);
      showToast('Failed to add serial to master list', 'error');
    }
  };

  const handleEditSerial = async (oldSerial: string) => {
    if (!editSerialValue.trim() || editSerialValue.trim() === oldSerial) return;

    // Check if new serial already exists
    const existingSerial = masterDataList.find(item =>
      item.container_number === editSerialValue.trim() && item.container_number !== oldSerial
    );
    if (existingSerial) {
      showToast('Serial already exists in master list', 'error');
      return;
    }

    try {
      const masterDataItem = masterDataList.find(item => item.container_number === oldSerial);
      if (!masterDataItem) return;

      const request: UpdateMasterDataRequest = {
        container_number: editSerialValue.trim()
      };

      const updatedMasterData = await projectAPI.updateMasterData(masterDataItem.id, request);
      setMasterDataList(prev => prev.map(item =>
        item.id === masterDataItem.id ? updatedMasterData : item
      ));
      setEditingSerial(null);
      setEditSerialValue('');
      showToast(`Serial updated from "${oldSerial}" to "${editSerialValue.trim()}"`, 'success');

      // Log the action
      if (user?.username) {
        AuditLogger.logButtonClick(user.username, 'Edit Master Serial', 'Project Data');
      }
    } catch (error: any) {
      console.error('Error updating serial:', error);
      showToast('Failed to update serial', 'error');
    }
  };

  const handleDeleteSerial = async (serial: string) => {
    try {
      const masterDataItem = masterDataList.find(item => item.container_number === serial);
      if (!masterDataItem) return;

      await projectAPI.deleteMasterData(masterDataItem.id);
      setMasterDataList(prev => prev.filter(item => item.id !== masterDataItem.id));
      setDeleteConfirmSerial(null);
      showToast(`Serial "${serial}" removed from master list`, 'success');

      // Log the action
      if (user?.username) {
        AuditLogger.logButtonClick(user.username, 'Delete Master Serial', 'Project Data');
      }
    } catch (error: any) {
      console.error('Error deleting serial:', error);
      showToast('Failed to delete serial', 'error');
    }
  };

  const startEdit = (serial: string) => {
    setEditingSerial(serial);
    setEditSerialValue(serial);
  };

  const cancelEdit = () => {
    setEditingSerial(null);
    setEditSerialValue('');
  };

  // Horizontal scroll handlers for verification matrix with synchronization
  const handleMatrixScroll = (direction: 'left' | 'right') => {
    const headerContainer = document.getElementById('matrix-header-scroll');
    const dataContainers = document.querySelectorAll('.matrix-data-scroll');

    if (headerContainer) {
      const scrollAmount = 220; // Scroll by 2 columns (110px each)
      const newScrollPosition = direction === 'left'
        ? Math.max(0, matrixScrollPosition - scrollAmount)
        : matrixScrollPosition + scrollAmount;

      // Scroll header container
      headerContainer.scrollTo({
        left: newScrollPosition,
        behavior: 'smooth'
      });

      // Scroll all data containers
      dataContainers.forEach(container => {
        (container as HTMLElement).scrollTo({
          left: newScrollPosition,
          behavior: 'smooth'
        });
      });

      setMatrixScrollPosition(newScrollPosition);
    }
  };

  // Synchronized scroll handler with performance optimization
  const handleSynchronizedScroll = useCallback((event: React.UIEvent<HTMLDivElement>) => {
    const target = event.target as HTMLElement;
    const scrollLeft = target.scrollLeft;

    // Update scroll position state immediately for responsive UI
    setMatrixScrollPosition(scrollLeft);

    // Synchronize all other scroll containers immediately for smooth experience
    const headerContainer = document.getElementById('matrix-header-scroll');
    const dataContainers = document.querySelectorAll('.matrix-data-scroll');

    if (headerContainer && headerContainer !== target) {
      headerContainer.scrollLeft = scrollLeft;
    }

    dataContainers.forEach(container => {
      if (container !== target) {
        (container as HTMLElement).scrollLeft = scrollLeft;
      }
    });

    // Update scroll arrows
    updateScrollArrows();
  }, []);

  const updateScrollArrows = useCallback(() => {
    const headerContainer = document.getElementById('matrix-header-scroll');
    if (headerContainer) {
      const { scrollLeft, scrollWidth, clientWidth } = headerContainer;
      setShowLeftArrow(scrollLeft > 0);
      setShowRightArrow(scrollLeft < scrollWidth - clientWidth - 1);
      setMatrixScrollPosition(scrollLeft);
    }
  }, []);

  // Initialize scroll arrows when project view data changes
  useEffect(() => {
    if (projectViewData?.images) {
      setTimeout(updateScrollArrows, 100); // Small delay to ensure DOM is updated
    }
  }, [projectViewData?.images, updateScrollArrows]);



  // Component to display image with authentication
  const ImageWithAuth: React.FC<{ imageId: string; imageName: string; className?: string }> = ({ imageId, imageName, className }) => {
    const [blobUrl, setBlobUrl] = useState<string | null>(null);
    const [isLoading, setIsLoading] = useState(true);
    const [hasError, setHasError] = useState(false);

    useEffect(() => {
      const loadImage = async () => {
        setIsLoading(true);
        setHasError(false);

        const url = await fetchImageBlob(imageId);
        if (url) {
          setBlobUrl(url);
        } else {
          setHasError(true);
        }
        setIsLoading(false);
      };

      loadImage();
    }, [imageId]);

    if (isLoading) {
      return (
        <div className="w-full h-full flex items-center justify-center text-gray-400">
          <div className="text-center">
            <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-gray-400 mx-auto mb-2"></div>
            <p className="text-sm">Loading image...</p>
          </div>
        </div>
      );
    }

    if (hasError || !blobUrl) {
      return (
        <div className="w-full h-full flex items-center justify-center text-gray-400">
          <div className="text-center">
            <ImageIcon className="w-12 h-12 mx-auto mb-2 opacity-50" />
            <p className="text-sm">No preview available</p>
          </div>
        </div>
      );
    }

    return (
      <img
        src={blobUrl}
        alt={imageName}
        className={className || "w-full h-full object-contain"}
        onError={() => setHasError(true)}
      />
    );
  };

  const loadActiveProjects = useCallback(async () => {
    try {
      setIsLoadingProjects(true);
      const response = await projectAPI.getActiveProjects();
      setActiveProjects(response.projects);
    } catch (error: any) {
      console.error('Error loading active projects:', error);
      showToast('Failed to load active projects', 'error');
    } finally {
      setIsLoadingProjects(false);
    }
  }, [showToast]);

  // Load active projects on component mount and log page view
  useEffect(() => {
    loadActiveProjects();

    // Log page view
    if (user?.username) {
      AuditLogger.logPageView(user.username, 'Project Data', document.referrer || 'Direct').catch(console.warn);
    }
  }, [loadActiveProjects, user?.username]);

  // Auto-select project from URL parameter
  useEffect(() => {
    const projectId = searchParams.get('projectId');
    if (projectId && activeProjects.length > 0) {
      const project = activeProjects.find(p => p.id === projectId);
      if (project) {
        handleProjectSelect(projectId);
      }
    }
  }, [searchParams, activeProjects]);

  const loadProjectDetails = async (projectId: string) => {
    try {
      setIsLoading(true);
      const project = await projectAPI.getProjectById(projectId);
      setSelectedProject(project);
    } catch (error: any) {
      console.error('Error loading project details:', error);
      showToast('Failed to load project details', 'error');
    } finally {
      setIsLoading(false);
    }
  };

  const loadVerificationData = async (projectId: string) => {
    try {
      setIsLoadingVerification(true);
      const verification = await projectAPI.getVerificationStatus(projectId);
      setVerificationData(verification);
    } catch (error: any) {
      console.error('Error loading verification data:', error);
      showToast('Failed to load verification data', 'error');
    } finally {
      setIsLoadingVerification(false);
    }
  };

  const loadProjectViewData = async (projectId: string) => {
    try {
      setIsLoadingProjectView(true);
      const response = await projectAPI.getProjectViewData(projectId);
      console.log('Project view data response:', response);
      setProjectViewData(response.data);
    } catch (error: any) {
      console.error('Error loading project view data:', error);
      showToast('Failed to load project view data', 'error');
    } finally {
      setIsLoadingProjectView(false);
    }
  };

  const handleProjectSelect = async (projectId: string) => {
    if (projectId) {
      // Log project selection
      if (user?.username) {
        const project = activeProjects.find(p => p.id === projectId);
        if (project) {
          await AuditLogger.logButtonClick(user.username, 'Select Project', 'Project Data', `Project: ${project.name}`);
        }
      }

      loadProjectDetails(projectId);
      loadVerificationData(projectId);
      loadProjectViewData(projectId);
      loadMasterData(projectId);
    } else {
      setSelectedProject(null);
      setVerificationData(null);
      setProjectViewData(null);
      setMasterDataList([]);
    }
  };

  const getStatusBadge = (status: ProjectStatus) => {
    const statusConfig = {
      [ProjectStatus.ACTIVE]: { color: 'bg-green-100 text-green-800 border-green-200', label: 'Active' },
      [ProjectStatus.COMPLETED]: { color: 'bg-blue-100 text-blue-800 border-blue-200', label: 'Completed' },
      [ProjectStatus.ARCHIVED]: { color: 'bg-gray-100 text-gray-800 border-gray-200', label: 'Archived' },
      [ProjectStatus.DELETED]: { color: 'bg-red-100 text-red-800 border-red-200', label: 'Deleted' },
    };

    const config = statusConfig[status] || statusConfig[ProjectStatus.ACTIVE];
    return (
      <Badge className={`${config.color} border font-medium`}>
        {config.label}
      </Badge>
    );
  };

  const formatDate = (dateString?: string) => {
    if (!dateString) return 'Not specified';
    return new Date(dateString).toLocaleDateString('en-US', {
      year: 'numeric',
      month: 'long',
      day: 'numeric'
    });
  };

  const formatDateTime = (dateString?: string) => {
    if (!dateString) return 'Not specified';
    return new Date(dateString).toLocaleString('en-US', {
      year: 'numeric',
      month: 'short',
      day: 'numeric',
      hour: '2-digit',
      minute: '2-digit'
    });
  };

  // Derived completion and effective status for UI (fallback-safe)
  const effectiveStatus = projectViewData?.status ?? selectedProject?.status ?? ProjectStatus.ACTIVE;
  const totalFromPdf = projectViewData?.summary?.totalMasterSerialNos ?? 0;
  const matchedFromPdf = projectViewData?.summary?.matchedSerialNos ?? 0;
  const completionPct = projectViewData?.completionPercentage ?? (
    totalFromPdf > 0 ? Math.round((matchedFromPdf / totalFromPdf) * 10000) / 100 : 0
  );

  // Helper to get container numbers from master data using useMemo for performance
  const masterList = useMemo(() => {
    return masterDataList.map(item => item.container_number);
  }, [masterDataList]);

  return (
    <div className="min-h-screen bg-z-ivory">
      <style dangerouslySetInnerHTML={{
        __html: `
          .scrollbar-hide {
            -ms-overflow-style: none;
            scrollbar-width: none;
          }
          .scrollbar-hide::-webkit-scrollbar {
            display: none;
          }
          .w-30 {
            width: 120px;
          }
          .matrix-cell {
            overflow: hidden;
          }
          .matrix-cell.single-image {
            min-width: auto;
            max-width: none;
          }
          .matrix-header-cell {
            overflow: hidden;
            text-overflow: ellipsis;
            white-space: nowrap;
            position: relative;
          }
          .matrix-header-cell.single-image {
            min-width: auto;
            max-width: none;
          }
          .matrix-header-cell:hover .tooltip {
            visibility: visible;
            opacity: 1;
          }
          .tooltip {
            visibility: hidden;
            opacity: 0;
            position: absolute;
            z-index: 1000;
            bottom: 125%;
            left: 50%;
            transform: translateX(-50%);
            background-color: #1f2937;
            color: white;
            text-align: center;
            padding: 8px 12px;
            border-radius: 6px;
            font-size: 12px;
            font-weight: normal;
            white-space: nowrap;
            box-shadow: 0 4px 6px -1px rgba(0, 0, 0, 0.1), 0 2px 4px -1px rgba(0, 0, 0, 0.06);
            transition: opacity 0.2s, visibility 0.2s;
            max-width: 200px;
            word-break: break-all;
          }
          .tooltip::after {
            content: "";
            position: absolute;
            top: 100%;
            left: 50%;
            margin-left: -5px;
            border-width: 5px;
            border-style: solid;
            border-color: #1f2937 transparent transparent transparent;
          }
        `
      }} />
      {/* Header Section */}
      <div className="bg-z-pale-green shadow-sm border-b border-gray-200">
        <div className="max-w-7xl mx-auto px-6 py-8">
          <div className="flex items-center justify-between">
            <div className="flex items-center space-x-4">
              <div className="w-12 h-12 rounded-xl flex items-center justify-center shadow-lg bg-white/80">
                <Database className="w-6 h-6 text-gray-700" />
              </div>
              <div>
                <h1 className="text-3xl font-bold text-gray-900" style={{ fontFamily: 'Georgia, serif' }}>Project Data</h1>
                {/* <p className="text-gray-600" style={{ fontFamily: 'Verdana, sans-serif' }}>View and analyze pharmaceutical shipment project information</p> */}
              </div>
            </div>
            <Button
              onClick={loadActiveProjects}
              disabled={isLoadingProjects}
              variant="outline"
              className="flex items-center space-x-2"
            >
              <RefreshCw className={`w-4 h-4 ${isLoadingProjects ? 'animate-spin' : ''}`} />
              <span>Refresh</span>
            </Button>
          </div>

          {/* Project Selection in Hero Section */}
          <div className="mt-6">
            {/* Project Dropdown */}
            <div className="flex items-center space-x-4">
              <label className="text-sm font-medium text-gray-700 whitespace-nowrap" style={{ fontFamily: 'Verdana, sans-serif' }}>
                Active Projects ({activeProjects.length}):
              </label>
              <div className="min-w-[300px]">
                <Select onValueChange={handleProjectSelect} disabled={isLoadingProjects} value={selectedProject?.id || ""}>
                  <SelectTrigger className="h-10 bg-white/80 text-sm w-full">
                    <SelectValue placeholder={isLoadingProjects ? "Loading projects..." : activeProjects.length === 0 ? "No projects available" : "Select a project"} />
                  </SelectTrigger>
                  <SelectContent className="min-w-[300px]">
                    {activeProjects.length === 0 ? (
                      <SelectItem value="no-projects" disabled>
                        <span className="text-gray-500">No active projects found</span>
                      </SelectItem>
                    ) : (
                      activeProjects.map((project) => (
                        <SelectItem key={project.id} value={project.id}>
                          <div className="flex flex-col items-start w-full">
                            <span className="font-medium text-left">{project.name}</span>
                            <span className="text-xs text-gray-500 text-left">
                              Created: {formatDate(project.createdAt)}
                            </span>
                          </div>
                        </SelectItem>
                      ))
                    )}
                  </SelectContent>
                </Select>
              </div>
            </div>
          </div>
        </div>
      </div>

      {/* Content Section */}
      <div className="max-w-7xl mx-auto px-6 py-8">
        <div className="w-full">
            {isLoading ? (
              <Card className="bg-z-light-green shadow-lg border border-gray-200 rounded-xl">
                <CardContent className="p-12 text-center">
                  <div className="flex flex-col items-center space-y-4">
                    <div className="w-8 h-8 border-2 border-blue-500 border-t-transparent rounded-full animate-spin"></div>
                    <p className="text-gray-600">Loading project details...</p>
                  </div>
                </CardContent>
              </Card>
            ) : selectedProject ? (
              <div className="space-y-6">
                {/* Project Header */}
                <Card className="bg-z-light-green shadow-lg border border-gray-200 rounded-xl">
                  <CardHeader className="border-b border-gray-200 p-6 bg-z-pale-green">
                    <div className="flex items-start justify-between">
                      <div className="flex items-center space-x-3">
                        <CardTitle className="text-2xl font-bold text-gray-900" style={{ fontFamily: 'Georgia, serif' }}>
                          {selectedProject.name}
                        </CardTitle>
                        {getStatusBadge(selectedProject.status)}
                      </div>
                      <div className="text-right">
                        <p className="text-sm text-gray-500">Created by</p>
                        <p className="font-semibold text-gray-900">{selectedProject.createdByUsername}</p>
                      </div>
                    </div>
                    {selectedProject.description && (
                      <div className="mt-4">
                        <p className="text-gray-700 leading-relaxed" style={{ fontFamily: 'Verdana, sans-serif' }}>
                          {selectedProject.description}
                        </p>
                      </div>
                    )}
                  </CardHeader>
                </Card>

                {/* Tabbed Content */}
                <Tabs value={activeTab} onValueChange={async (newTab) => {
                  // Log tab switch
                  if (user?.username && selectedProject) {
                    await AuditLogger.logTabSwitch(user.username, activeTab, newTab, 'Project Data');
                  }
                  setActiveTab(newTab);
                }} className="w-full">
                  <TabsList className="grid w-full grid-cols-2 bg-z-pale-green">
                    <TabsTrigger value="details" className="data-[state=active]:bg-white data-[state=active]:text-gray-900">
                      <FileText className="w-4 h-4 mr-2" />
                      Project Details
                    </TabsTrigger>
                    <TabsTrigger value="verification" className="data-[state=active]:bg-white data-[state=active]:text-gray-900">
                      <Search className="w-4 h-4 mr-2" />
                      Data Verification
                    </TabsTrigger>
                  </TabsList>

                  <TabsContent value="details" className="mt-4">
                    <Card className="bg-z-light-green shadow-lg border border-gray-200 rounded-xl">
                      <CardContent className="p-4 space-y-4">

                    {/* Shipment Details Section */}
                    <div className="space-y-2">
                      <div className="flex items-center space-x-2 pb-2 border-b border-gray-100">
                        <div className="p-1 bg-blue-50 rounded-lg">
                          <Truck className="w-4 h-4 text-blue-600" />
                        </div>
                        <h3 className="text-base font-semibold text-slate-900" style={{ fontFamily: 'Georgia, serif' }}>Shipment Details</h3>
                      </div>
                      <div className="grid grid-cols-2 md:grid-cols-4 gap-3">
                        <div>
                          <p className="text-xs text-gray-500">Shipper</p>
                          <p className="text-sm font-medium">{selectedProject.shipper || 'Not specified'}</p>
                        </div>
                        <div>
                          <p className="text-xs text-gray-500">Shipment ID</p>
                          <p className="text-sm font-medium">{selectedProject.shipmentId || 'Not specified'}</p>
                        </div>
                        <div>
                          <p className="text-xs text-gray-500">Invoice</p>
                          <p className="text-sm font-medium">{selectedProject.invoice || 'Not specified'}</p>
                        </div>
                        <div>
                          <p className="text-xs text-gray-500">Package Lot</p>
                          <p className="text-sm font-medium">{selectedProject.packageLot || 'Not specified'}</p>
                        </div>
                      </div>
                    </div>

                    {/* Product Details Section */}
                    <div className="space-y-2">
                      <div className="flex items-center space-x-2 pb-2 border-b border-gray-100">
                        <div className="p-1 bg-green-50 rounded-lg">
                          <Package className="w-4 h-4 text-green-600" />
                        </div>
                        <h3 className="text-base font-semibold text-slate-900" style={{ fontFamily: 'Georgia, serif' }}>Product Details</h3>
                      </div>
                      <div className="grid grid-cols-2 md:grid-cols-4 gap-3">
                        <div>
                          <p className="text-xs text-gray-500">Compound</p>
                          <p className="text-sm font-medium">{selectedProject.compound || 'Not specified'}</p>
                        </div>
                        <div>
                          <p className="text-xs text-gray-500">Quantity</p>
                          <p className="text-sm font-medium">{selectedProject.quantity || 'Not specified'}</p>
                        </div>
                        <div>
                          <p className="text-xs text-gray-500">Expiry Date</p>
                          <p className="text-sm font-medium">{formatDate(selectedProject.expDate)}</p>
                        </div>
                        <div>
                          <p className="text-xs text-gray-500">Invoice Date</p>
                          <p className="text-sm font-medium">{formatDate(selectedProject.invoiceDate)}</p>
                        </div>
                      </div>
                    </div>

                    {/* Study Information Section */}
                    <div className="space-y-2">
                      <div className="flex items-center space-x-2 pb-2 border-b border-gray-100">
                        <div className="p-1 bg-purple-50 rounded-lg">
                          <FileText className="w-4 h-4 text-purple-600" />
                        </div>
                        <h3 className="text-base font-semibold text-slate-900" style={{ fontFamily: 'Georgia, serif' }}>Study Information</h3>
                      </div>
                      <div className="grid grid-cols-2 md:grid-cols-4 gap-3">
                        <div>
                          <p className="text-xs text-gray-500">Protocol</p>
                          <p className="text-sm font-medium">{selectedProject.protocol || 'Not specified'}</p>
                        </div>
                        <div>
                          <p className="text-xs text-gray-500">Site</p>
                          <p className="text-sm font-medium">{selectedProject.site || 'Not specified'}</p>
                        </div>
                        <div>
                          <p className="text-xs text-gray-500">Example Container Number</p>
                          <p className="text-sm font-medium">
                            {selectedProject.exampleContainerNumber || 'Not provided'}
                          </p>
                        </div>
                        <div>
                          <p className="text-xs text-gray-500">Remarks</p>
                          <p className="text-sm font-medium text-gray-700">
                            {selectedProject.remarks || 'No remarks provided'}
                          </p>
                        </div>
                      </div>
                    </div>

                    {/* Timeline Section */}
                    <div className="space-y-2">
                      <div className="flex items-center space-x-2 pb-2 border-b border-gray-100">
                        <div className="p-1 bg-orange-50 rounded-lg">
                          <Clock className="w-4 h-4 text-orange-600" />
                        </div>
                        <h3 className="text-base font-semibold text-slate-900" style={{ fontFamily: 'Georgia, serif' }}>Timeline</h3>
                      </div>
                      <div className="grid grid-cols-2 gap-3">
                        <div className="flex items-center space-x-2">
                          <div className="w-2 h-2 bg-green-500 rounded-full"></div>
                          <div>
                            <p className="text-sm font-medium">Created</p>
                            <p className="text-xs text-gray-500">{formatDateTime(selectedProject.createdAt)}</p>
                          </div>
                        </div>
                        <div className="flex items-center space-x-2">
                          <div className="w-2 h-2 bg-blue-500 rounded-full"></div>
                          <div>
                            <p className="text-sm font-medium">Last Updated</p>
                            <p className="text-xs text-gray-500">{formatDateTime(selectedProject.updatedAt)}</p>
                          </div>
                        </div>
                      </div>
                    </div>

                    {/* Processing Status Section */}
                    <div className="space-y-2">
                      <div className="flex items-center space-x-2 pb-2 border-b border-gray-100">
                        <div className="p-1 bg-indigo-50 rounded-lg">
                          <BarChart3 className="w-4 h-4 text-indigo-600" />
                        </div>
                        <h3 className="text-base font-semibold text-slate-900" style={{ fontFamily: 'Georgia, serif' }}>Processing Status</h3>
                      </div>
                      <div className="grid grid-cols-2 md:grid-cols-4 gap-3">
                        {/* Master Data Status */}
                        <div className="text-center">
                          <div className={`w-12 h-12 mx-auto rounded-full flex items-center justify-center mb-2 ${
                            selectedProject.masterDataProcessed
                              ? 'bg-green-100 text-green-600'
                              : 'bg-gray-100 text-gray-400'
                          }`}>
                            {selectedProject.masterDataProcessed ? (
                              <CheckCircle className="w-6 h-6" />
                            ) : (
                              <AlertCircle className="w-6 h-6" />
                            )}
                          </div>
                          <h4 className="text-sm font-semibold text-gray-900 mb-1">Master Data</h4>
                          <p className={`text-xs ${
                            selectedProject.masterDataProcessed ? 'text-green-600' : 'text-gray-500'
                          }`}>
                            {selectedProject.masterDataProcessed ? 'Processed' : 'Pending'}
                          </p>
                          <p className="text-xs text-gray-500">
                            Count: {selectedProject.masterDataCount}
                          </p>
                        </div>

                        {/* Images Status */}
                        <div className="text-center">
                          <div className="w-12 h-12 mx-auto rounded-full bg-blue-100 text-blue-600 flex items-center justify-center mb-2">
                            <FileText className="w-6 h-6" />
                          </div>
                          <h4 className="text-sm font-semibold text-gray-900 mb-1">Images</h4>
                          <p className="text-xs text-blue-600">
                            {selectedProject.processedImages} / {selectedProject.totalImages}
                          </p>
                          <p className="text-xs text-gray-500">
                            Failed: {selectedProject.failedImages}
                          </p>
                        </div>

                        {/* Processing Progress */}
                        <div className="text-center">
                          <div className="w-12 h-12 mx-auto rounded-full bg-purple-100 text-purple-600 flex items-center justify-center mb-2">
                            <BarChart3 className="w-6 h-6" />
                          </div>
                          <h4 className="text-sm font-semibold text-gray-900 mb-1">Processing</h4>
                          <p className="text-xs text-purple-600">
                            {selectedProject.processingProgress.toFixed(1)}%
                          </p>
                          <div className="w-full bg-gray-200 rounded-full h-1 mt-1">
                            <div
                              className="bg-purple-600 h-1 rounded-full transition-all duration-300"
                              style={{ width: `${selectedProject.processingProgress}%` }}
                            ></div>
                          </div>
                        </div>

                        {/* Master Data Progress */}
                        <div className="text-center">
                          <div className="w-12 h-12 mx-auto rounded-full bg-orange-100 text-orange-600 flex items-center justify-center mb-2">
                            <Database className="w-6 h-6" />
                          </div>
                          <h4 className="text-sm font-semibold text-gray-900 mb-1">Data Progress</h4>
                          <p className="text-xs text-orange-600">
                            {selectedProject.masterDataProgress.toFixed(1)}%
                          </p>
                          <div className="w-full bg-gray-200 rounded-full h-1 mt-1">
                            <div
                              className="bg-orange-600 h-2 rounded-full transition-all duration-300"
                              style={{ width: `${selectedProject.masterDataProgress}%` }}
                            ></div>
                          </div>
                        </div>
                      </div>
                    </div>
                      </CardContent>
                    </Card>
                  </TabsContent>

                  <TabsContent value="verification" className="mt-6">
                    {isLoadingProjectView ? (
                      <Card className="bg-z-light-green shadow-lg border border-gray-200 rounded-xl">
                        <CardContent className="p-12 text-center">
                          <div className="flex flex-col items-center space-y-4">
                            <div className="w-8 h-8 border-2 border-blue-500 border-t-transparent rounded-full animate-spin"></div>
                            <p className="text-gray-600">Loading project data...</p>
                          </div>
                        </CardContent>
                      </Card>
                    ) : projectViewData ? (
                      <div className="space-y-6">
                        {/* Project Data Header */}
                        <div className="bg-z-pale-green p-3 rounded-lg">
                          <div className="flex items-center space-x-2 mb-3">
                            <BarChart3 className="w-5 h-5 text-gray-700" />
                            <h3 className="text-lg font-semibold text-gray-900" style={{ fontFamily: 'Georgia, serif' }}>
                              IPTER - Uploaded Data View
                            </h3>
                          </div>
                          <div className="grid grid-cols-2 md:grid-cols-4 gap-3">
                            <div className="bg-z-ivory p-3 rounded-lg shadow-sm border border-gray-200">
                              <div className="flex items-center space-x-2">
                                <div className="w-8 h-8 bg-green-100 rounded-lg flex items-center justify-center">
                                  <Database className="w-4 h-4 text-green-600" />
                                </div>
                                <div>
                                  <p className="text-lg font-bold text-gray-900">{projectViewData.masterData?.length || 0}</p>
                                  <p className="text-xs text-gray-600">Master Data</p>
                                </div>
                              </div>
                            </div>
                            <div className="bg-z-ivory p-3 rounded-lg shadow-sm border border-gray-200">
                              <div className="flex items-center space-x-2">
                                <div className="w-8 h-8 bg-green-100 rounded-lg flex items-center justify-center">
                                  <CheckCircle className="w-4 h-4 text-green-600" />
                                </div>
                                <div>
                                  <p className="text-lg font-bold text-gray-900">{projectViewData.summary?.matchedSerialNos || 0}</p>
                                  <p className="text-xs text-gray-600">Matched</p>
                                </div>
                              </div>
                            </div>
                            <div className="bg-z-ivory p-3 rounded-lg shadow-sm border border-gray-200">
                              <div className="flex items-center space-x-2">
                                <div className="w-8 h-8 bg-orange-100 rounded-lg flex items-center justify-center">
                                  <AlertTriangle className="w-4 h-4 text-orange-600" />
                                </div>
                                <div>
                                  <p className="text-lg font-bold text-gray-900">{projectViewData.summary?.unmatchedSerialNos || 0}</p>
                                  <p className="text-xs text-gray-600">Unmatched</p>
                                </div>
                              </div>
                            </div>
                            <div className="bg-z-ivory p-3 rounded-lg shadow-sm border border-gray-200">
                              <div className="flex items-center justify-between">
                                <div className="flex items-center space-x-2">
                                  <div className="w-8 h-8 bg-purple-100 rounded-lg flex items-center justify-center">
                                    <BarChart3 className="w-4 h-4 text-purple-600" />
                                  </div>
                                  <div>
                                    <p className="text-xs text-gray-600">Completion</p>
                                    <p className="text-lg font-bold text-gray-900">{completionPct.toFixed(1)}%</p>
                                  </div>
                                </div>
                                <div>
                                  {getStatusBadge(effectiveStatus)}
                                </div>
                              </div>
                            </div>
                          </div>
                        </div>



                        {/* Modern Verification Dashboard */}
                        {masterList.length > 0 && (
                          <div className="space-y-4">
                            {/* Compact Image Overview */}
                            <Card className="bg-z-light-green shadow-lg border border-gray-200 rounded-xl">
                              <CardHeader className="border-b border-gray-200 bg-z-pale-green">
                                <CardTitle className="text-lg font-semibold text-gray-900 flex items-center space-x-2">
                                  <ImageIcon className="w-5 h-5 text-gray-700" />
                                  <span>Image Verification Overview</span>
                                  <Badge variant="outline" className="ml-auto">
                                    {projectViewData.images?.length || 0} images
                                  </Badge>
                                </CardTitle>
                              </CardHeader>
                              <CardContent className="p-4 bg-z-light-green">
                                <div className="space-y-2">
                                  {projectViewData.images && projectViewData.images.map((image, index) => {
                                    const matchedCount = image.extractedContainers.filter(serial =>
                                      masterList.includes(serial)
                                    ).length;
                                    const unmatchedCount = image.extractedContainers.filter(serial =>
                                      !masterList.includes(serial)
                                    ).length;
                                    const avgConfidence = Object.values(image.containerConfidences).reduce((a, b) => a + b, 0) / Object.values(image.containerConfidences).length || 0;
                                    const verificationRate = image.extractedContainers.length > 0 ? Math.round((matchedCount / image.extractedContainers.length) * 100) : 0;

                                    return (
                                      <div key={image.imageId} className="grid grid-cols-12 gap-4 items-center p-3 bg-z-ivory rounded-lg hover:bg-z-sky/20 transition-colors border border-gray-200">
                                        {/* Left side - Image info (5 columns) */}
                                        <div className="col-span-5 flex items-center space-x-3">
                                          <div className="w-10 h-10 bg-blue-100 rounded-lg flex items-center justify-center flex-shrink-0">
                                            <span className="text-sm font-bold text-blue-600">{index + 1}</span>
                                          </div>
                                          <div className="min-w-0 flex-1">
                                            <h4 className="font-medium text-gray-900 text-sm truncate" title={image.imageName}>
                                              {image.imageName.length > 25 ? `${image.imageName.substring(0, 25)}...` : image.imageName}
                                            </h4>
                                            <p className="text-xs text-gray-500 truncate">
                                              {new Date(image.uploadedAt).toLocaleDateString()} • {image.extractedContainers.length} containers
                                            </p>
                                          </div>
                                        </div>

                                        {/* Middle - Quick stats (4 columns) */}
                                        <div className="col-span-4 flex items-center justify-center space-x-6">
                                          <div className="text-center">
                                            <p className="text-sm font-bold text-green-600">{matchedCount}</p>
                                            <p className="text-xs text-gray-500">Matched</p>
                                          </div>
                                          <div className="text-center">
                                            <p className="text-sm font-bold text-orange-600">{unmatchedCount}</p>
                                            <p className="text-xs text-gray-500">Unmatched</p>
                                          </div>
                                          <div className="text-center">
                                            <Badge className={`text-xs ${
                                              avgConfidence >= 90 ? 'bg-green-100 text-green-800' :
                                              avgConfidence >= 80 ? 'bg-orange-100 text-orange-800' : 'bg-red-100 text-red-800'
                                            }`}>
                                              {Math.round(avgConfidence)}%
                                            </Badge>
                                          </div>
                                        </div>

                                        {/* Right side - Action (3 columns) */}
                                        <div className="col-span-3 flex justify-end">
                                          <Dialog>
                                          <DialogTrigger asChild>
                                            <Button variant="outline" size="sm" className="flex items-center space-x-2">
                                              <Eye className="w-4 h-4" />
                                              <span>View Details</span>
                                            </Button>
                                          </DialogTrigger>
                                          <DialogContent className="max-w-6xl max-h-[95vh] overflow-hidden">
                                            <DialogHeader>
                                              <DialogTitle className="flex items-center space-x-2">
                                                <ImageIcon className="w-5 h-5" />
                                                <span>{image.imageName}</span>
                                              </DialogTitle>
                                            </DialogHeader>

                                            <div className="h-[80vh] flex flex-col mt-4">
                                              {/* Main Content Area */}
                                              <div className="flex-1 grid grid-cols-1 lg:grid-cols-2 gap-6 mb-6">
                                                {/* Left: Image Preview */}
                                                <div className="space-y-4">
                                                  <h3 className="text-lg font-semibold text-gray-900">Image Preview</h3>
                                                  <div className="relative bg-gray-100 rounded-lg overflow-hidden h-96">
                                                    <ImageWithAuth
                                                      imageId={image.imageId}
                                                      imageName={image.imageName}
                                                      className="w-full h-full object-contain"
                                                    />
                                                  </div>


                                                  {/* Image metadata */}
                                                  <div className="bg-gray-50 rounded-lg p-4 space-y-2">
                                                    <div className="flex justify-between">
                                                      <span className="text-sm text-gray-600">Uploaded:</span>
                                                      <span className="text-sm font-medium">{new Date(image.uploadedAt).toLocaleString()}</span>
                                                    </div>
                                                    <div className="flex justify-between">
                                                      <span className="text-sm text-gray-600">Average Confidence:</span>
                                                      <Badge className={`text-xs ${
                                                        avgConfidence >= 90 ? 'bg-green-100 text-green-800' :
                                                        avgConfidence >= 80 ? 'bg-orange-100 text-orange-800' : 'bg-red-100 text-red-800'
                                                      }`}>
                                                        {Math.round(avgConfidence)}%
                                                      </Badge>
                                                    </div>
                                                  </div>
                                                </div>

                                                {/* Right: Extracted Containers */}
                                                <div className="space-y-4">
                                                  <h3 className="text-lg font-semibold text-gray-900">Extracted Containers</h3>
                                                  <div className="bg-white border rounded-lg h-96 overflow-y-auto">
                                                    <div className="p-4 space-y-2">
                                                      {image.extractedContainers.map((container, idx) => (
                                                        <div key={idx} className="flex items-center justify-between p-3 bg-gray-50 rounded-lg border hover:bg-gray-100 transition-colors">
                                                          <span className="text-sm font-mono font-medium">{container}</span>
                                                          <div className="flex items-center space-x-3">
                                                            <Badge variant={masterList.includes(container) ? "default" : "destructive"} className="text-xs">
                                                              {masterList.includes(container) ? "Matched" : "Unmatched"}
                                                            </Badge>
                                                            <span className={`text-xs font-medium px-2 py-1 rounded ${
                                                              (image.containerConfidences[container] || 0) >= 90 ? 'bg-green-100 text-green-800' :
                                                              (image.containerConfidences[container] || 0) >= 80 ? 'bg-orange-100 text-orange-800' : 'bg-red-100 text-red-800'
                                                            }`}>
                                                              {image.containerConfidences[container] || 0}%
                                                            </span>
                                                          </div>
                                                        </div>
                                                      ))}
                                                    </div>
                                                  </div>
                                                </div>
                                              </div>

                                              {/* Bottom: Statistics */}
                                              <div className="border-t pt-4">
                                                <div className="grid grid-cols-4 gap-4">
                                                  <div className="text-center p-4 bg-blue-50 rounded-lg">
                                                    <p className="text-2xl font-bold text-blue-600">{image.extractedContainers.length}</p>
                                                    <p className="text-sm text-blue-700">Total Extracted</p>
                                                  </div>
                                                  <div className="text-center p-4 bg-green-50 rounded-lg">
                                                    <p className="text-2xl font-bold text-green-600">{matchedCount}</p>
                                                    <p className="text-sm text-green-700">Matched</p>
                                                  </div>
                                                  <div className="text-center p-4 bg-orange-50 rounded-lg">
                                                    <p className="text-2xl font-bold text-orange-600">{unmatchedCount}</p>
                                                    <p className="text-sm text-orange-700">Unmatched</p>
                                                  </div>
                                                  <div className="text-center p-4 bg-gray-50 rounded-lg">
                                                    <p className="text-2xl font-bold text-gray-900">{verificationRate}%</p>
                                                    <p className="text-sm text-gray-700">Verification Rate</p>
                                                    <div className="w-full bg-gray-200 rounded-full h-2 mt-2">
                                                      <div
                                                        className={`h-2 rounded-full transition-all duration-500 ${
                                                          verificationRate >= 90 ? 'bg-gradient-to-r from-green-400 to-green-600' :
                                                          verificationRate >= 70 ? 'bg-gradient-to-r from-yellow-400 to-orange-500' :
                                                          'bg-gradient-to-r from-red-400 to-red-600'
                                                        }`}
                                                        style={{ width: `${verificationRate}%` }}
                                                      ></div>
                                                    </div>
                                                  </div>
                                                </div>
                                              </div>
                                            </div>


                                          </DialogContent>
                                        </Dialog>
                                        </div>
                                      </div>
                                    );
                                  })}
                                </div>

                                {/* Empty State */}
                                {(!projectViewData.images || projectViewData.images.length === 0) && (
                                  <div className="text-center py-8">
                                    <ImageIcon className="w-12 h-12 text-gray-300 mx-auto mb-3" />
                                    <h3 className="text-base font-medium text-gray-900 mb-1">No Images Found</h3>
                                    <p className="text-sm text-gray-500">Upload some images to see verification results here.</p>
                                  </div>
                                )}
                              </CardContent>
                            </Card>

                            {/* Creative Master Data Verification Layout */}
                            <Card className="bg-z-light-green shadow-xl border border-gray-200 rounded-2xl overflow-hidden relative">
                              <CardHeader className="border-b border-gray-200 bg-gradient-to-r from-z-pale-green to-z-light-green">
                                <CardTitle className="text-xl font-bold text-gray-900 flex items-center justify-between">
                                  <div className="flex items-center space-x-3">
                                    <div className="w-10 h-10 bg-white/80 rounded-xl flex items-center justify-center shadow-sm">
                                      <Database className="w-5 h-5 text-gray-700" />
                                    </div>
                                    <span>Master Data Verification Matrix</span>
                                  </div>
                                  <Button
                                    onClick={() => setIsAddingSerial(true)}
                                    className="bg-z-sky hover:bg-z-sky/80 text-gray-800 border border-gray-300"
                                    size="sm"
                                  >
                                    <Plus className="w-4 h-4 mr-2" />
                                    Add Serial
                                  </Button>
                                </CardTitle>
                                <CardDescription className="text-sm text-gray-600 mt-2">
                                  Cross-reference view of serial verification across all uploaded images • {masterList.length} total serials
                                </CardDescription>

                                {/* Search and Filter Controls */}
                                <div className="mt-4 flex flex-col sm:flex-row gap-3">
                                  <div className="flex-1">
                                    <div className="relative">
                                      <Search className="absolute left-3 top-1/2 transform -translate-y-1/2 text-gray-400 w-4 h-4" />
                                      <Input
                                        placeholder="Search serial numbers..."
                                        value={matrixSearchTerm}
                                        onChange={(e) => setMatrixSearchTerm(e.target.value)}
                                        className="pl-10 bg-white/80 border-gray-300 focus:border-blue-500"
                                      />
                                    </div>
                                  </div>
                                  <div className="flex gap-2">
                                    <Select value={matrixStatusFilter} onValueChange={(value: 'all' | 'verified' | 'unverified') => setMatrixStatusFilter(value)}>
                                      <SelectTrigger className="w-40 bg-white/80">
                                        <SelectValue />
                                      </SelectTrigger>
                                      <SelectContent>
                                        <SelectItem value="all">All Status</SelectItem>
                                        <SelectItem value="verified">Verified Only</SelectItem>
                                        <SelectItem value="unverified">Unverified Only</SelectItem>
                                      </SelectContent>
                                    </Select>
                                    {(matrixSearchTerm || matrixStatusFilter !== 'all') && (
                                      <Button
                                        variant="outline"
                                        size="sm"
                                        onClick={() => {
                                          setMatrixSearchTerm('');
                                          setMatrixStatusFilter('all');
                                        }}
                                        className="bg-white/80"
                                      >
                                        <X className="w-4 h-4 mr-1" />
                                        Clear
                                      </Button>
                                    )}
                                  </div>
                                </div>
                              </CardHeader>
                              <CardContent className="p-8">
                                {/* Add New Serial Form */}
                                {isAddingSerial && (
                                  <div className="mb-6 p-4 bg-z-ivory rounded-lg border border-gray-200">
                                    <div className="flex items-center space-x-3">
                                      <Input
                                        placeholder="Enter new serial number..."
                                        value={newSerial}
                                        onChange={(e) => setNewSerial(e.target.value)}
                                        onKeyDown={(e) => e.key === 'Enter' && handleAddSerial()}
                                        className="flex-1"
                                        autoFocus
                                      />
                                      <Button
                                        onClick={handleAddSerial}
                                        className="bg-green-600 hover:bg-green-700 text-white"
                                        size="sm"
                                      >
                                        <Save className="w-4 h-4 mr-2" />
                                        Save
                                      </Button>
                                      <Button
                                        onClick={() => {
                                          setIsAddingSerial(false);
                                          setNewSerial('');
                                        }}
                                        variant="outline"
                                        size="sm"
                                      >
                                        <X className="w-4 h-4 mr-2" />
                                        Cancel
                                      </Button>
                                    </div>
                                  </div>
                                )}

                                {(() => {
                                  const images = projectViewData.images || [];

                                  // Dynamic CSS classes based on number of images
                                  const matrixCellClass = images.length > 10
                                    ? 'matrix-cell'
                                    : 'matrix-cell w-full';
                                  const matrixHeaderCellClass = images.length > 10
                                    ? 'matrix-header-cell'
                                    : 'matrix-header-cell w-full';

                                  // Create verification matrix data using managed master list
                                  const allVerificationMatrix = masterList.map((serial: string) => {
                                    const verifications = images.map(img => {
                                      const isVerified = img.extractedContainers.includes(serial);
                                      return {
                                        imageId: img.imageId,
                                        imageName: img.imageName,
                                        isVerified,
                                        confidence: isVerified ? (img.containerConfidences[serial] || 0) : 0,
                                        uploadedAt: img.uploadedAt
                                      };
                                    });

                                    const totalVerified = verifications.filter(v => v.isVerified).length;
                                    const avgConfidence = totalVerified > 0
                                      ? verifications.filter(v => v.isVerified).reduce((sum, v) => sum + v.confidence, 0) / totalVerified
                                      : 0;

                                    return {
                                      serial,
                                      verifications,
                                      totalVerified,
                                      avgConfidence,
                                      status: totalVerified > 0 ? 'verified' : 'unverified'
                                    };
                                  });

                                  // Filter and sort verification matrix
                                  const verificationMatrix = allVerificationMatrix
                                    .filter(item => {
                                      const matchesSearch = item.serial.toLowerCase().includes(matrixSearchTerm.toLowerCase());
                                      const matchesStatus = matrixStatusFilter === 'all' || item.status === matrixStatusFilter;
                                      return matchesSearch && matchesStatus;
                                    })
                                    .sort((a, b) => {
                                      // Sort verified items first, then by average confidence
                                      if (a.status === 'verified' && b.status === 'unverified') return -1;
                                      if (a.status === 'unverified' && b.status === 'verified') return 1;
                                      if (a.status === 'verified' && b.status === 'verified') {
                                        return b.avgConfidence - a.avgConfidence; // Higher confidence first
                                      }
                                      return a.serial.localeCompare(b.serial); // Alphabetical for unverified
                                    });

                                  const verifiedCount = verificationMatrix.filter(item => item.status === 'verified').length;
                                  const unverifiedCount = verificationMatrix.filter(item => item.status === 'unverified').length;

                                  return (
                                    <div className="space-y-3">
                                      {/* Summary Stats */}
                                      <div className="grid grid-cols-3 gap-2">
                                        <div className="text-center p-2 bg-z-ivory rounded-lg border border-gray-200">
                                          <div className="text-lg font-bold text-green-600 mb-1">{verifiedCount}</div>
                                          <div className="text-xs font-medium text-gray-700">Verified</div>
                                        </div>
                                        <div className="text-center p-2 bg-z-ivory rounded-lg border border-gray-200">
                                          <div className="text-lg font-bold text-blue-600 mb-1">{masterList.length}</div>
                                          <div className="text-xs font-medium text-gray-700">Total Serials</div>
                                        </div>
                                        <div className="text-center p-2 bg-z-ivory rounded-lg border border-gray-200">
                                          <div className="text-lg font-bold text-orange-600 mb-1">{unverifiedCount}</div>
                                          <div className="text-xs font-medium text-gray-700">Unverified</div>
                                        </div>
                                      </div>

                                      {/* Matrix Header with Horizontal Scrolling */}
                                      <div className="bg-white rounded-lg border border-gray-200 shadow-sm overflow-hidden">
                                        {/* Navigation arrows for horizontal scrolling */}
                                        {images.length > 12 && (
                                          <div className="absolute top-1/2 left-2 z-10 transform -translate-y-1/2">
                                            <Button
                                              onClick={() => handleMatrixScroll('left')}
                                              variant="outline"
                                              size="sm"
                                              className={`bg-white/90 shadow-lg ${!showLeftArrow ? 'opacity-50 cursor-not-allowed' : ''}`}
                                              disabled={!showLeftArrow}
                                            >
                                              <ChevronLeft className="w-4 h-4" />
                                            </Button>
                                          </div>
                                        )}
                                        {images.length > 12 && (
                                          <div className="absolute top-1/2 right-2 z-10 transform -translate-y-1/2">
                                            <Button
                                              onClick={() => handleMatrixScroll('right')}
                                              variant="outline"
                                              size="sm"
                                              className={`bg-white/90 shadow-lg ${!showRightArrow ? 'opacity-50 cursor-not-allowed' : ''}`}
                                              disabled={!showRightArrow}
                                            >
                                              <ChevronRight className="w-4 h-4" />
                                            </Button>
                                          </div>
                                        )}

                                        <div
                                          id="matrix-header-scroll"
                                          className={`${images.length > 12 ? 'overflow-x-auto scrollbar-hide' : ''}`}
                                          onScroll={handleSynchronizedScroll}
                                        >
                                          <div className="grid gap-0" style={{
                                            gridTemplateColumns: images.length > 0
                                              ? images.length === 1
                                                ? `150px 1fr 80px` // Single image takes full available space
                                                : images.length <= 10
                                                  ? `150px repeat(${images.length}, 1fr) 80px` // Images share remaining space equally
                                                  : images.length <= 12
                                                    ? `150px repeat(${images.length}, minmax(110px, 1fr)) 80px`
                                                    : `150px repeat(${images.length}, 110px) 80px` // Fixed width with scroll for many images
                                              : '150px 1fr 80px', // Fixed: Use proper grid layout for no images state
                                            minWidth: images.length > 12 ? `${150 + (images.length * 110) + 80}px` : 'auto'
                                          }}>
                                            {/* Master Data Header */}
                                            <div className="bg-z-pale-green border-r border-gray-200 sticky left-0 z-20">
                                              <div className="font-semibold text-gray-900 text-sm flex items-center p-2 h-12">
                                                <Hash className="w-4 h-4 mr-2 text-gray-600" />
                                                Master Data
                                              </div>
                                            </div>

                                            {/* Image Headers */}
                                            {images.length > 0 ? (
                                              images.map((image) => (
                                                <div key={image.imageId} className={`bg-z-pale-green border-r border-gray-200 last:border-r-0 ${matrixHeaderCellClass} ${images.length === 1 ? 'single-image' : ''}`}>
                                                  <div className="p-2 h-12 flex flex-col justify-center text-center w-full relative group">
                                                    <div className="font-medium text-gray-900 text-xs truncate w-full px-1">
                                                      {image.imageName}
                                                    </div>
                                                    {/* Tooltip */}
                                                    <div className="absolute bottom-full left-1/2 transform -translate-x-1/2 mb-2 px-2 py-1 bg-gray-800 text-white text-xs rounded shadow-lg opacity-0 group-hover:opacity-100 transition-opacity duration-200 pointer-events-none z-50 whitespace-nowrap">
                                                      {image.imageName}
                                                      <div className="absolute top-full left-1/2 transform -translate-x-1/2 w-0 h-0 border-l-4 border-r-4 border-t-4 border-transparent border-t-gray-800"></div>
                                                    </div>
                                                  </div>
                                                </div>
                                              ))
                                            ) : (
                                              <div className="bg-z-pale-green p-2 text-center text-gray-500 text-sm h-12 flex items-center justify-center">
                                                No images uploaded
                                              </div>
                                            )}

                                            {/* Actions Header */}
                                            <div className="bg-z-pale-green border-l border-gray-200 sticky right-0 z-20">
                                              <div className="flex items-center justify-center p-2 h-12">
                                                <Settings className="w-4 h-4 text-gray-600" />
                                              </div>
                                            </div>
                                          </div>
                                        </div>
                                      </div>

                                      {/* Matrix Content */}
                                      <div className="space-y-1">
                                        {verificationMatrix.map((item) => (
                                          <div key={item.serial} className="bg-white rounded-lg border border-gray-200 shadow-sm hover:shadow-md transition-shadow duration-200 overflow-hidden">
                                            <div
                                              className={`matrix-data-scroll ${images.length > 12 ? 'overflow-x-auto scrollbar-hide' : ''}`}
                                              onScroll={handleSynchronizedScroll}
                                            >
                                              <div className="grid gap-0" style={{
                                                gridTemplateColumns: images.length > 0
                                                  ? images.length === 1
                                                    ? `150px 1fr 80px` // Single image takes full available space
                                                    : images.length <= 10
                                                      ? `150px repeat(${images.length}, 1fr) 80px` // Images share remaining space equally
                                                      : images.length <= 12
                                                        ? `150px repeat(${images.length}, minmax(110px, 1fr)) 80px`
                                                        : `150px repeat(${images.length}, 110px) 80px` // Fixed width with scroll for many images
                                                  : '150px 1fr 80px', // Fixed: Use proper grid layout for no images state
                                                minWidth: images.length > 12 ? `${150 + (images.length * 110) + 80}px` : 'auto'
                                              }}>
                                                {/* Master Data Column */}
                                                <div className="border-r border-gray-200 p-2 sticky left-0 z-10 bg-white">
                                                  <div className="flex items-center space-x-2">
                                                    <div className={`w-6 h-6 rounded-lg flex items-center justify-center ${
                                                      item.status === 'verified'
                                                        ? 'bg-green-100 border border-green-300'
                                                        : 'bg-gray-100 border border-gray-300'
                                                    }`}>
                                                      {item.status === 'verified' ? (
                                                        <CheckCircle className="w-3 h-3 text-green-600" />
                                                      ) : (
                                                        <XCircle className="w-3 h-3 text-gray-500" />
                                                      )}
                                                    </div>
                                                    <div className="flex-1 min-w-0">
                                                      {editingSerial === item.serial ? (
                                                        <Input
                                                          value={editSerialValue}
                                                          onChange={(e) => setEditSerialValue(e.target.value)}
                                                          onKeyDown={(e) => e.key === 'Enter' && handleEditSerial(item.serial)}
                                                          className="font-mono text-xs h-8"
                                                          autoFocus
                                                        />
                                                      ) : (
                                                        <div className="font-mono font-semibold text-gray-900 text-xs truncate" title={item.serial}>
                                                          {item.serial}
                                                        </div>
                                                      )}
                                                    </div>
                                                  </div>
                                                </div>

                                                {/* Image Verification Columns */}
                                                {images.length > 0 ? item.verifications.map((verification) => (
                                                  <div key={verification.imageId} className={`border-r border-gray-200 last:border-r-0 p-2 ${matrixCellClass} ${images.length === 1 ? 'single-image' : ''}`}>
                                                    <div className="flex items-center justify-center h-8 w-full">
                                                      {verification.isVerified ? (
                                                        <div className="w-full h-full rounded-lg border border-green-400 bg-green-50 hover:border-green-500 flex items-center justify-center transition-all duration-200 hover:scale-105 cursor-pointer">
                                                          <span className="font-mono text-xs font-semibold truncate px-1 text-green-700" title={item.serial}>
                                                            {item.serial.length > 10 ? `${item.serial.substring(0, 10)}...` : item.serial}
                                                          </span>
                                                        </div>
                                                      ) : (
                                                        <div className="w-full h-full rounded-lg border border-gray-200 bg-gray-50 flex items-center justify-center">
                                                          <XCircle className="w-3 h-3 text-gray-400" />
                                                        </div>
                                                      )}
                                                    </div>
                                                  </div>
                                                )) : (
                                                  <div className="p-2 text-center text-gray-500 text-sm flex items-center justify-center h-8">
                                                    No verification data
                                                  </div>
                                                )}

                                                {/* Actions Column */}
                                                <div className="border-l border-gray-200 p-2 sticky right-0 z-10 bg-white">
                                                  <div className="flex items-center justify-center space-x-1">
                                                    {editingSerial === item.serial ? (
                                                      <div className="flex space-x-1">
                                                        <Button
                                                          onClick={() => handleEditSerial(item.serial)}
                                                          className="bg-green-600 hover:bg-green-700 text-white h-6 w-6 p-0"
                                                          size="sm"
                                                        >
                                                          <Save className="w-3 h-3" />
                                                        </Button>
                                                        <Button
                                                          onClick={cancelEdit}
                                                          variant="outline"
                                                          size="sm"
                                                          className="h-6 w-6 p-0"
                                                        >
                                                          <X className="w-3 h-3" />
                                                        </Button>
                                                      </div>
                                                    ) : (
                                                      <div className="flex space-x-1">
                                                        <Button
                                                          onClick={() => startEdit(item.serial)}
                                                          variant="outline"
                                                          size="sm"
                                                          className="text-blue-600 hover:text-blue-700 h-6 w-6 p-0"
                                                        >
                                                          <Edit className="w-3 h-3" />
                                                        </Button>
                                                        <Button
                                                          onClick={() => setDeleteConfirmSerial(item.serial)}
                                                          variant="outline"
                                                          size="sm"
                                                          className="text-red-600 hover:text-red-700 h-6 w-6 p-0"
                                                        >
                                                          <Trash2 className="w-3 h-3" />
                                                        </Button>
                                                      </div>
                                                    )}
                                                  </div>
                                                </div>
                                              </div>
                                            </div>
                                          </div>
                                        ))}
                                      </div>
                                    </div>
                                  );
                                })()}

                                {/* Delete Confirmation Dialog */}
                                {deleteConfirmSerial && (
                                  <Dialog open={!!deleteConfirmSerial} onOpenChange={() => setDeleteConfirmSerial(null)}>
                                    <DialogContent className="sm:max-w-md">
                                      <DialogHeader>
                                        <DialogTitle className="flex items-center space-x-2">
                                          <AlertTriangle className="w-5 h-5 text-red-600" />
                                          <span>Confirm Deletion</span>
                                        </DialogTitle>
                                      </DialogHeader>
                                      <div className="py-4">
                                        <p className="text-gray-600">
                                          Are you sure you want to delete the serial number{' '}
                                          <span className="font-semibold text-gray-900">"{deleteConfirmSerial}"</span>?
                                        </p>
                                        <p className="text-sm text-gray-500 mt-2">
                                          This action cannot be undone.
                                        </p>
                                      </div>
                                      <div className="flex justify-end space-x-3">
                                        <Button
                                          onClick={() => setDeleteConfirmSerial(null)}
                                          variant="outline"
                                        >
                                          Cancel
                                        </Button>
                                        <Button
                                          onClick={() => handleDeleteSerial(deleteConfirmSerial)}
                                          className="bg-red-600 hover:bg-red-700 text-white"
                                        >
                                          Delete
                                        </Button>
                                      </div>
                                    </DialogContent>
                                  </Dialog>
                                )}
                              </CardContent>
                            </Card>
                          </div>
                        )}
                      </div>
                    ) : (
                      <Card className="bg-z-light-green shadow-lg border border-gray-200 rounded-xl">
                        <CardContent className="p-12 text-center">
                          <div className="flex flex-col items-center space-y-4">
                            <div className="w-16 h-16 rounded-full flex items-center justify-center bg-white/80">
                              <Eye className="w-8 h-8 text-gray-700" />
                            </div>
                            <div>
                              <h3 className="text-lg font-semibold text-gray-900 mb-2" style={{ fontFamily: 'Georgia, serif' }}>
                                No Project Data Available
                              </h3>
                              <p className="text-gray-600">
                                Please upload images to see verification data.
                              </p>
                            </div>
                          </div>
                        </CardContent>
                      </Card>
                    )}
                  </TabsContent>
                </Tabs>
              </div>
            ) : (
              <Card className="bg-z-light-green shadow-lg border border-gray-200 rounded-xl">
                <CardContent className="p-12 text-center">
                  <div className="flex flex-col items-center space-y-4">
                    <div className="w-16 h-16 rounded-full flex items-center justify-center bg-white/80">
                      <Eye className="w-8 h-8 text-gray-700" />
                    </div>
                    <div>
                      <h3 className="text-lg font-semibold text-gray-900 mb-2" style={{ fontFamily: 'Georgia, serif' }}>
                        Select a Project
                      </h3>
                      <p className="text-gray-600" style={{ fontFamily: 'Verdana, sans-serif' }}>
                        Choose a project from the dropdown to view detailed information
                      </p>
                    </div>
                  </div>
                </CardContent>
              </Card>
            )}
        </div>
      </div>
    </div>
  );
};

export default ProjectData;
